# LiveDesk: AI support copilot on always-fresh data

LiveDesk drafts replies to customer-support tickets using **Claude**. It answers from help-centre articles (RAG over **pgvector**) and from live order data (tool calls). That data reaches LiveDesk through **Debezium CDC**. Every change in the shop's database streams through **Kafka** into LiveDesk's own read models and vector index, so a changed order status or an edited refund policy shows up in answers within seconds, with no nightly re-indexing. A support agent approves, edits or rejects every draft before anything reaches the customer.

**Stack:** Java 25 · Spring Boot 4.0 · Debezium 3.7 (Kafka Connect) · Apache Kafka 4 (KRaft) · PostgreSQL 17 + pgvector · Claude (Anthropic Java SDK, tool use + structured output) · Spring AI (local embeddings, vector store) · Flyway · Micrometer/Prometheus · Docker Compose

```
 Shop database (schema "shop": the existing system)          LiveDesk
 ┌───────────────────────────────────────────┐
 │ customers  orders  help_articles  tickets │
 └──────────────────────┬────────────────────┘
                        │ WAL (wal_level=logical, pgoutput)
                        ▼
        Debezium Postgres connector (Kafka Connect)
        • email/phone columns excluded at the source
        • flattened events + __op / __source_ts_ms / __deleted
                        │
     Kafka: cdc.customers  cdc.orders  cdc.help_articles  cdc.support_tickets   (key = primary key)
            │             │             │                    │
            ▼             ▼             ▼                    ▼
     customer_snapshot  order_snapshot  article indexer     ticket listener (own consumers)
                          │             chunk → embed →       │
                          │             pgvector upsert/      ▼
                          │             delete in sync      Copilot
                          │                │                • guardrails: PII redaction, injection check
                          └──── tools ─────┴──── RAG ──────• Claude: tool calls + JSON reply with citations
                         get_order_status   search_help_center  • citation + output checks
                         list_customer_orders                    │
                                                                 ▼
                                    reply_draft (PENDING_APPROVAL)  ◄── GET /api/drafts
                                    approve (as is / edited) → reply written back to the shop
                                    reject → nothing sent
```

## What it shows

* **CDC pipeline:** Debezium reads Postgres's write-ahead log, so LiveDesk picks up every change, including writes made outside any API (back-office tools, SQL scripts, batch jobs). The shop's code needs no changes.
* **Embeddings kept in sync on update and delete:** an edited article is re-chunked and re-embedded. A deleted or unpublished article is removed from the index straight away, so the copilot can't quote a policy that no longer exists.
* **RAG with verified citations:** Claude has to name the articles it used. LiveDesk drops any citation to an article that wasn't in the retrieved context.
* **LLM tool calling with authorization:** the order tools are bound to the ticket's verified customer, so a ticket can't read someone else's order, whatever it says.
* **Guardrails:** emails, phone numbers, card numbers (Luhn-checked) and IBANs (mod-97-checked) are redacted before anything goes to the model. Prompt-injection patterns flag the draft for the agent. The draft is checked for leaked personal data before an agent sees it.
* **Human in the loop:** drafts wait in an approval queue, and the agent approves, edits or rejects each one. Approval writes the reply back to the shop in the same transaction, and optimistic locking stops two agents from sending the same draft twice.

## Measured

Everything ran on one laptop (i5-1135G7, Docker Desktop): Postgres, Kafka, Kafka Connect and the app.

| Path (measured by the app's own metrics) | p50 | p95 | max |
|---|---|---|---|
| Order change committed in the shop → received by LiveDesk (`livedesk_cdc_lag`, 20 changes) | 0.49 s | 0.90 s | 0.96 s |
| Help article edited → re-chunked, re-embedded and searchable (`livedesk_index_freshness`, 10 edits) | 0.84 s | 1.24 s | 1.21 s |

p95 values are histogram estimates, which is why one sits slightly above the max. Most of the order lag is Debezium's default 500 ms WAL poll interval (`poll.interval.ms`), and lowering it trades more polling load for less lag. All dead-letter topics stayed empty. The first request after a cold start is slower while the embedding model loads.

## Design decisions

| Decision | Why |
|---|---|
| **Log-based CDC (Debezium)** instead of dual writes or polling | The shop keeps writing to its own tables as before. Nothing is missed, deletes included, and there's no polling load on the shop database. |
| **Read models in LiveDesk's own schema** | The copilot never queries the shop's tables. Its order tools read `order_snapshot`, which CDC keeps current, so the shop's database isn't on the request path and the two can be split into separate databases. |
| **Stale-event guard** (`source_ts_ms`) on every read model | A replayed or reordered event can't roll an order or article back to older data. |
| **Content hash per article** | Changes that don't touch the text (e.g. `updated_at`) don't trigger re-embedding. |
| **Delete-then-add per article, deterministic chunk IDs** | An article that gets shorter leaves no stale chunks behind, and re-processing an event is idempotent. |
| **Topic key = primary key, 3 partitions** | All changes to one row stay in order, and different rows are processed in parallel. |
| **Tickets on their own listener container** | Drafting calls Claude and takes seconds. Order and article updates never queue behind it. |
| **Retries with backoff, then `.DLT` topics** | Transient Claude errors (429/5xx/network) are retried, and a poison message is parked instead of blocking its partition. Permanent errors (e.g. no credentials) produce a draft marked "AI unavailable" for the agent to write by hand. |
| **`column.exclude.list` for email and phone** | Contact details never leave the shop database, so they can't leak into prompts or logs. |
| **Structured output with an explicit JSON schema** | Claude's final answer always matches `{reply, citedArticleIds, confidence, needsHumanAttention, attentionReason}`, so there's no fragile text parsing. |
| **Manual tool loop** (not the SDK tool runner) | Each request gets tools scoped to its customer, every call is logged for the agent's audit trail, and the round count is capped. |
| **Server-side refusal fallback** | If a safety classifier declines, the API retries on a fallback model, and the draft is marked unavailable rather than failing. |
| **Local embeddings** (all-MiniLM-L6-v2 via Spring AI Transformers) | Indexing costs nothing per document and needs no second AI provider. |

## Run it

Prerequisites: Docker, and Java 25 if you run the app outside Docker.

```bash
cp .env.example .env                       # add ANTHROPIC_API_KEY
docker compose up -d                       # Postgres (wal_level=logical) + Kafka + Kafka Connect (Debezium)
./gradlew bootRun                          # or: docker compose --profile app up --build
```

The app registers the Debezium connector on startup through the Kafka Connect REST API, and retries until Connect is ready. The first start downloads the embedding model (~90 MB) into a cache volume.

You can authenticate to Claude with `ant auth login` instead of an API key. Without credentials, the CDC pipeline, search and approval queue all still work, and drafts are marked "AI unavailable" for the agent to write by hand. Set `AI_ENABLED=false` to skip Claude entirely.

* Swagger UI: http://localhost:8080/swagger-ui.html
* Pipeline status: http://localhost:8080/api/cdc/status
* Metrics: http://localhost:8080/actuator/prometheus (`livedesk_cdc_lag_*`, `livedesk_index_freshness_*`, `livedesk_copilot_latency_*`)

### Try it: the answer changes when the data changes

```bash
# 1. Ask about a refund. ORD-1002 was delivered 10 days ago, inside the 30-day window.
curl -X POST localhost:8080/api/copilot/ask -H 'Content-Type: application/json' \
     -d '{"customerId":1,"question":"Can I still get a refund for ORD-1002?"}'

# 2. The shop shortens its refund window to 7 days. This writes to the shop table only.
curl -X PUT localhost:8080/api/shop/articles/1 -H 'Content-Type: application/json' -d '{
  "title":"Refund policy","category":"Refunds","published":true,
  "body":"You can request a refund within 7 days of delivery for any item in its original condition."}'

# 3. Ask again a second later: the answer now cites the 7-day policy and says the window has passed.

# Or change data directly in SQL. Debezium sees that too:
docker compose exec postgres psql -U livedesk -c \
  "UPDATE shop.orders SET status='OUT_FOR_DELIVERY', updated_at=now() WHERE id='ORD-1003'"
```

### Try it: ticket → AI draft → human approval

```bash
# A customer opens a ticket. The email address is redacted before the model sees it.
curl -X POST localhost:8080/api/shop/tickets -H 'Content-Type: application/json' -d '{
  "customerId":1,"subject":"Where is my order?",
  "body":"Hi, when will ORD-1001 arrive? You can reach me at sam.patel@example.com"}'

# The draft appears in the queue with citations, tool calls and guardrail flags
curl "localhost:8080/api/drafts?status=PENDING_APPROVAL"

# The agent approves it as written, or sends an edited version
curl -X POST localhost:8080/api/drafts/<draftId>/approve -H 'Content-Type: application/json' \
     -d '{"reviewer":"agent.anna","editedReply":"Hi Sam, ..."}'
```

## Project layout

```
controller/   REST endpoints (shop simulator, copilot, approval queue, CDC status) + RFC 9457 errors
service/      interfaces;  service/impl/  implementations (CDC sync, indexer, guardrails, copilot, drafts)
repository/   Spring Data JPA
entity/       JPA entities: shop source tables and LiveDesk read models
dto/          API, CDC event and AI DTOs (entities never leave the service layer)
messaging/    Kafka listeners for the Debezium topics
config/       Kafka topics + error handling, Debezium connector registration, Anthropic client, properties
```

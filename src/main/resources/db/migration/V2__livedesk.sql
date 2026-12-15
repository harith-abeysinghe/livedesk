-- LiveDesk's own data. Everything here is derived from the CDC stream or written by LiveDesk itself.

-- Read models kept in sync by Debezium change events. source_ts_ms is the commit time in the shop database:
-- events older than what is stored are ignored, so a replayed or reordered event can't roll data back.
CREATE TABLE customer_snapshot
(
    customer_id  BIGINT PRIMARY KEY,
    first_name   VARCHAR(80) NOT NULL,
    source_ts_ms BIGINT      NOT NULL,
    synced_at    TIMESTAMPTZ NOT NULL
);

CREATE TABLE order_snapshot
(
    order_id          VARCHAR(20) PRIMARY KEY,
    customer_id       BIGINT         NOT NULL,
    status            VARCHAR(30)    NOT NULL,
    total_amount      NUMERIC(12, 2) NOT NULL,
    currency          CHAR(3)        NOT NULL,
    carrier           VARCHAR(40),
    tracking_number   VARCHAR(60),
    expected_delivery TIMESTAMPTZ,
    delivered_at      TIMESTAMPTZ,
    shop_updated_at   TIMESTAMPTZ,
    source_ts_ms      BIGINT         NOT NULL,
    synced_at         TIMESTAMPTZ    NOT NULL
);
CREATE INDEX idx_order_snapshot_customer ON order_snapshot (customer_id);

-- One row per help article in the vector index: lets the indexer skip re-embedding unchanged text.
CREATE TABLE article_index_state
(
    article_id   BIGINT PRIMARY KEY,
    title        VARCHAR(200) NOT NULL,
    content_hash CHAR(64)     NOT NULL,
    chunk_count  INT          NOT NULL,
    source_ts_ms BIGINT       NOT NULL,
    indexed_at   TIMESTAMPTZ  NOT NULL
);

-- AI-drafted replies waiting for a human. One draft per ticket.
CREATE TABLE reply_draft
(
    id                    UUID PRIMARY KEY,
    ticket_id             BIGINT      NOT NULL UNIQUE,
    customer_id           BIGINT      NOT NULL,
    subject               VARCHAR(200) NOT NULL,
    customer_message      TEXT        NOT NULL, -- after PII redaction
    draft_reply           TEXT,
    final_reply           TEXT,
    status                VARCHAR(20) NOT NULL,
    ai_available          BOOLEAN     NOT NULL,
    confidence            VARCHAR(10),
    needs_human_attention BOOLEAN     NOT NULL,
    attention_reason      TEXT,
    citations             JSONB       NOT NULL DEFAULT '[]',
    tool_calls            JSONB       NOT NULL DEFAULT '[]',
    guardrail_flags       JSONB       NOT NULL DEFAULT '[]',
    model                 VARCHAR(60),
    generation_ms         BIGINT,
    reviewed_by           VARCHAR(80),
    review_note           TEXT,
    edited                BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at            TIMESTAMPTZ NOT NULL,
    reviewed_at           TIMESTAMPTZ,
    version               BIGINT      NOT NULL DEFAULT 0
);
CREATE INDEX idx_reply_draft_status ON reply_draft (status, created_at);

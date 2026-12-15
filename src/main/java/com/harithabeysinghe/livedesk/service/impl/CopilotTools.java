package com.harithabeysinghe.livedesk.service.impl;

import com.anthropic.core.JsonValue;
import com.anthropic.models.beta.messages.BetaTool;
import com.harithabeysinghe.livedesk.dto.KnowledgeChunkDto;
import com.harithabeysinghe.livedesk.dto.OrderToolViewDto;
import com.harithabeysinghe.livedesk.entity.OrderSnapshot;
import com.harithabeysinghe.livedesk.repository.OrderSnapshotRepository;
import com.harithabeysinghe.livedesk.service.KnowledgeBaseService;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * The backend tools Claude may call while drafting one reply. An instance is created per request and is bound to
 * that request's verified customer, so the model can never read another customer's orders, whatever the message says.
 */
final class CopilotTools {

    static final String GET_ORDER_STATUS = "get_order_status";
    static final String LIST_CUSTOMER_ORDERS = "list_customer_orders";
    static final String SEARCH_HELP_CENTER = "search_help_center";

    static final List<BetaTool> DEFINITIONS = List.of(
            tool(GET_ORDER_STATUS,
                    "Returns the live status of one of the current customer's orders: status, carrier, tracking number, "
                            + "expected delivery and delivery date. Use it whenever the customer asks about a specific order.",
                    Map.of("order_id", Map.of("type", "string",
                            "description", "The order ID exactly as the customer wrote it, e.g. ORD-1001")),
                    List.of("order_id")),
            tool(LIST_CUSTOMER_ORDERS,
                    "Lists the current customer's 10 most recent orders with their live status. Use it when the customer "
                            + "refers to an order without giving its ID.",
                    Map.of(), List.of()),
            tool(SEARCH_HELP_CENTER,
                    "Searches the help centre for policy or how-to information not already in <help_articles>. "
                            + "Returns article excerpts with their article IDs for citation.",
                    Map.of("query", Map.of("type", "string", "description", "What to look up, in a few words")),
                    List.of("query")));

    record Outcome(String content, boolean error) {
    }

    private final Long customerId;
    private final OrderSnapshotRepository orderSnapshotRepository;
    private final KnowledgeBaseService knowledgeBaseService;
    private final JsonMapper jsonMapper;
    private final int searchTopK;
    /** Receives every chunk a search returns, so citations to them can be verified afterwards. */
    private final Consumer<KnowledgeChunkDto> retrievedChunks;

    CopilotTools(Long customerId, OrderSnapshotRepository orderSnapshotRepository,
                 KnowledgeBaseService knowledgeBaseService, JsonMapper jsonMapper, int searchTopK,
                 Consumer<KnowledgeChunkDto> retrievedChunks) {
        this.customerId = customerId;
        this.orderSnapshotRepository = orderSnapshotRepository;
        this.knowledgeBaseService = knowledgeBaseService;
        this.jsonMapper = jsonMapper;
        this.searchTopK = searchTopK;
        this.retrievedChunks = retrievedChunks;
    }

    Outcome execute(String name, Map<?, ?> input) {
        return switch (name) {
            case GET_ORDER_STATUS -> getOrderStatus(stringArg(input, "order_id"));
            case LIST_CUSTOMER_ORDERS -> listCustomerOrders();
            case SEARCH_HELP_CENTER -> searchHelpCenter(stringArg(input, "query"));
            default -> new Outcome("Unknown tool: " + name, true);
        };
    }

    private Outcome getOrderStatus(String orderId) {
        if (customerId == null) {
            return new Outcome("No verified customer is attached to this conversation, so order details can't be "
                    + "shared. Ask the customer to contact us from the email address on their account.", false);
        }
        if (orderId == null || orderId.isBlank() || orderId.length() > 20) {
            return new Outcome("order_id must be an order ID such as ORD-1001.", true);
        }
        return orderSnapshotRepository.findByOrderIdAndCustomerId(orderId.strip().toUpperCase(Locale.ROOT), customerId)
                .map(order -> new Outcome(jsonMapper.writeValueAsString(view(order)), false))
                .orElseGet(() -> new Outcome("No order " + orderId.strip() + " was found on this customer's account.", false));
    }

    private Outcome listCustomerOrders() {
        if (customerId == null) {
            return new Outcome("No verified customer is attached to this conversation.", false);
        }
        List<OrderToolViewDto> orders = orderSnapshotRepository.findTop10ByCustomerIdOrderByShopUpdatedAtDesc(customerId)
                .stream().map(CopilotTools::view).toList();
        return new Outcome(jsonMapper.writeValueAsString(orders), false);
    }

    private Outcome searchHelpCenter(String query) {
        if (query == null || query.isBlank()) {
            return new Outcome("query must not be empty.", true);
        }
        List<KnowledgeChunkDto> chunks = knowledgeBaseService.search(query, searchTopK);
        chunks.forEach(retrievedChunks);
        if (chunks.isEmpty()) {
            return new Outcome("No help-centre article matches that query.", false);
        }
        return new Outcome(CopilotServiceImpl.formatArticles(chunks), false);
    }

    private static OrderToolViewDto view(OrderSnapshot o) {
        return new OrderToolViewDto(o.getOrderId(), o.getStatus(), o.getTotalAmount(), o.getCurrency(), o.getCarrier(),
                o.getTrackingNumber(), o.getExpectedDelivery(), o.getDeliveredAt(), o.getShopUpdatedAt());
    }

    private static String stringArg(Map<?, ?> input, String key) {
        Object value = input == null ? null : input.get(key);
        return value == null ? null : String.valueOf(value);
    }

    private static BetaTool tool(String name, String description, Map<String, Object> properties, List<String> required) {
        return BetaTool.builder()
                .name(name)
                .description(description)
                .strict(true)
                .inputSchema(BetaTool.InputSchema.builder()
                        .properties(JsonValue.from(properties))
                        .required(required)
                        .putAdditionalProperty("additionalProperties", JsonValue.from(false))
                        .build())
                .build();
    }
}

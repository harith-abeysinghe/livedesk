package com.harithabeysinghe.livedesk.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.Instant;

/** Debezium event for shop.orders (decimals arrive as strings, timestamptz as ISO-8601). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderChangeDto(
        String id,
        @JsonProperty("customer_id") Long customerId,
        String status,
        @JsonProperty("total_amount") BigDecimal totalAmount,
        String currency,
        String carrier,
        @JsonProperty("tracking_number") String trackingNumber,
        @JsonProperty("expected_delivery") Instant expectedDelivery,
        @JsonProperty("delivered_at") Instant deliveredAt,
        @JsonProperty("updated_at") Instant updatedAt,
        @JsonProperty("__op") String op,
        @JsonProperty("__source_ts_ms") Long sourceTsMs,
        @JsonProperty("__deleted") String deleted) implements CdcChange {
}

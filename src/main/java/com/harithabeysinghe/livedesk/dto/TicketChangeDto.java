package com.harithabeysinghe.livedesk.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

/** Debezium event for shop.support_tickets. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TicketChangeDto(
        Long id,
        @JsonProperty("customer_id") Long customerId,
        String subject,
        String body,
        String status,
        @JsonProperty("created_at") Instant createdAt,
        @JsonProperty("__op") String op,
        @JsonProperty("__source_ts_ms") Long sourceTsMs,
        @JsonProperty("__deleted") String deleted) implements CdcChange {
}

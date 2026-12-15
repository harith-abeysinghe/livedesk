package com.harithabeysinghe.livedesk.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** Debezium event for shop.customers. Email and phone are excluded by the connector. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CustomerChangeDto(
        Long id,
        @JsonProperty("first_name") String firstName,
        @JsonProperty("__op") String op,
        @JsonProperty("__source_ts_ms") Long sourceTsMs,
        @JsonProperty("__deleted") String deleted) implements CdcChange {
}

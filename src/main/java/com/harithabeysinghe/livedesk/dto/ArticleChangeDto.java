package com.harithabeysinghe.livedesk.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

/** Debezium event for shop.help_articles. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ArticleChangeDto(
        Long id,
        String title,
        String category,
        String body,
        Boolean published,
        @JsonProperty("updated_at") Instant updatedAt,
        @JsonProperty("__op") String op,
        @JsonProperty("__source_ts_ms") Long sourceTsMs,
        @JsonProperty("__deleted") String deleted) implements CdcChange {
}

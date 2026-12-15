package com.harithabeysinghe.livedesk.dto;

/** A help article the answer relied on. */
public record CitationDto(long articleId, String title, double similarity) {
}

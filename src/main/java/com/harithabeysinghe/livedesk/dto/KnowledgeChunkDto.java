package com.harithabeysinghe.livedesk.dto;

/** One retrieved piece of a help article. */
public record KnowledgeChunkDto(long articleId, String title, int chunkIndex, String text, double similarity) {
}

package com.harithabeysinghe.livedesk.dto;

import java.time.Instant;

public record ArticleResponseDto(long id, String title, String category, String body, boolean published,
                                 Instant updatedAt) {
}

package com.harithabeysinghe.livedesk.dto;

import com.harithabeysinghe.livedesk.entity.DraftStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record DraftResponseDto(UUID id,
                               long ticketId,
                               long customerId,
                               String subject,
                               String customerMessage,
                               String draftReply,
                               String finalReply,
                               DraftStatus status,
                               boolean aiAvailable,
                               String confidence,
                               boolean needsHumanAttention,
                               String attentionReason,
                               List<CitationDto> citations,
                               List<ToolCallDto> toolCalls,
                               List<String> guardrailFlags,
                               String model,
                               Long generationMs,
                               String reviewedBy,
                               String reviewNote,
                               boolean edited,
                               Instant createdAt,
                               Instant reviewedAt) {
}

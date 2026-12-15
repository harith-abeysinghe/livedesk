package com.harithabeysinghe.livedesk.dto;

import java.util.List;

/** What the copilot produced for one question or ticket. */
public record CopilotAnswerDto(boolean aiAvailable,
                               String answer,
                               String confidence,
                               boolean needsHumanAttention,
                               String attentionReason,
                               List<CitationDto> citations,
                               List<ToolCallDto> toolCalls,
                               List<String> guardrailFlags,
                               String redactedQuestion,
                               String model,
                               long latencyMs) {

    public static CopilotAnswerDto unavailable(String reason, GuardrailResultDto guardrails, long latencyMs) {
        return new CopilotAnswerDto(false, null, null, true, reason, List.of(), List.of(),
                guardrails.flags(), guardrails.redactedText(), null, latencyMs);
    }
}

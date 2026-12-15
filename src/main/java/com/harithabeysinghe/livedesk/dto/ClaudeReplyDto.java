package com.harithabeysinghe.livedesk.dto;

import java.util.List;

/** The structured output Claude returns as its final answer (JSON schema in CopilotServiceImpl). */
public record ClaudeReplyDto(String reply,
                             List<Long> citedArticleIds,
                             String confidence,
                             boolean needsHumanAttention,
                             String attentionReason) {
}

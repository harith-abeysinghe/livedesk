package com.harithabeysinghe.livedesk.service.impl;

import com.harithabeysinghe.livedesk.dto.CitationDto;
import com.harithabeysinghe.livedesk.dto.DraftResponseDto;
import com.harithabeysinghe.livedesk.dto.ToolCallDto;
import com.harithabeysinghe.livedesk.entity.ReplyDraft;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

/** Maps drafts to DTOs, including the JSON audit columns. */
@Component
@RequiredArgsConstructor
class DraftMapper {

    private static final TypeReference<List<CitationDto>> CITATIONS = new TypeReference<>() {
    };
    private static final TypeReference<List<ToolCallDto>> TOOL_CALLS = new TypeReference<>() {
    };
    private static final TypeReference<List<String>> STRINGS = new TypeReference<>() {
    };

    private final JsonMapper jsonMapper;

    String toJson(Object value) {
        return jsonMapper.writeValueAsString(value);
    }

    DraftResponseDto toDto(ReplyDraft d) {
        return new DraftResponseDto(d.getId(), d.getTicketId(), d.getCustomerId(), d.getSubject(), d.getCustomerMessage(),
                d.getDraftReply(), d.getFinalReply(), d.getStatus(), d.isAiAvailable(), d.getConfidence(),
                d.isNeedsHumanAttention(), d.getAttentionReason(),
                jsonMapper.readValue(d.getCitations(), CITATIONS),
                jsonMapper.readValue(d.getToolCalls(), TOOL_CALLS),
                jsonMapper.readValue(d.getGuardrailFlags(), STRINGS),
                d.getModel(), d.getGenerationMs(), d.getReviewedBy(), d.getReviewNote(), d.isEdited(),
                d.getCreatedAt(), d.getReviewedAt());
    }
}

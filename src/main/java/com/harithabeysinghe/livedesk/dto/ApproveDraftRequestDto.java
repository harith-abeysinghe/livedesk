package com.harithabeysinghe.livedesk.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * @param reviewer    the support agent approving the reply
 * @param editedReply the agent's edited text; leave empty to send the AI draft as written
 */
public record ApproveDraftRequestDto(@NotBlank @Size(max = 80) String reviewer,
                                     @Size(max = 10000) String editedReply) {
}

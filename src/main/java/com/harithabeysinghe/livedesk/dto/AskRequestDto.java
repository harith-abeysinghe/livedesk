package com.harithabeysinghe.livedesk.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * A question for the copilot.
 *
 * @param customerId the verified customer the question is about; order tools are limited to their orders.
 *                   Leave empty for general policy questions.
 */
public record AskRequestDto(Long customerId, @NotBlank @Size(max = 4000) String question) {
}

package com.harithabeysinghe.livedesk.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** A customer contacting support, as the shop's contact form would record it. */
public record CreateTicketRequestDto(@NotNull Long customerId,
                                     @NotBlank @Size(max = 200) String subject,
                                     @NotBlank @Size(max = 10000) String body) {
}

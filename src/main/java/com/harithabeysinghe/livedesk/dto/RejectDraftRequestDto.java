package com.harithabeysinghe.livedesk.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectDraftRequestDto(@NotBlank @Size(max = 80) String reviewer,
                                    @NotBlank @Size(max = 2000) String reason) {
}

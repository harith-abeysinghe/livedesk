package com.harithabeysinghe.livedesk.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ArticleRequestDto(@NotBlank @Size(max = 200) String title,
                                @NotBlank @Size(max = 60) String category,
                                @NotBlank @Size(max = 20000) String body,
                                Boolean published) {
}

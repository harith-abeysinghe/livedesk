package com.harithabeysinghe.livedesk.controller;

import com.harithabeysinghe.livedesk.dto.AskRequestDto;
import com.harithabeysinghe.livedesk.dto.CopilotAnswerDto;
import com.harithabeysinghe.livedesk.dto.KnowledgeChunkDto;
import com.harithabeysinghe.livedesk.service.CopilotService;
import com.harithabeysinghe.livedesk.service.KnowledgeBaseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Copilot", description = "Ask the support copilot directly, and inspect what the vector index holds")
@Validated
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CopilotController {

    private final CopilotService copilotService;
    private final KnowledgeBaseService knowledgeBaseService;

    @Operation(summary = "Answer a support question from the help centre and live order data")
    @PostMapping("/copilot/ask")
    public CopilotAnswerDto ask(@Valid @RequestBody AskRequestDto request) {
        return copilotService.answer(request.customerId(), request.question());
    }

    @Operation(summary = "Semantic search over the indexed help articles (what the copilot retrieves)")
    @GetMapping("/knowledge/search")
    public List<KnowledgeChunkDto> search(@RequestParam @NotBlank String q,
                                          @RequestParam(defaultValue = "4") @Min(1) @Max(20) int topK) {
        return knowledgeBaseService.search(q, topK);
    }
}

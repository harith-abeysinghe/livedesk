package com.harithabeysinghe.livedesk.controller;

import com.harithabeysinghe.livedesk.dto.ApproveDraftRequestDto;
import com.harithabeysinghe.livedesk.dto.DraftResponseDto;
import com.harithabeysinghe.livedesk.dto.RejectDraftRequestDto;
import com.harithabeysinghe.livedesk.entity.DraftStatus;
import com.harithabeysinghe.livedesk.service.TicketDraftService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@Tag(name = "Approval queue", description = "AI-drafted replies; nothing reaches a customer until an agent approves it")
@RestController
@RequestMapping("/api/drafts")
@RequiredArgsConstructor
public class DraftController {

    private final TicketDraftService ticketDraftService;

    @Operation(summary = "List drafts: oldest first for a status, or the latest 100 when no status is given")
    @GetMapping
    public List<DraftResponseDto> list(@RequestParam(required = false) DraftStatus status) {
        return ticketDraftService.list(status);
    }

    @GetMapping("/{id}")
    public DraftResponseDto get(@PathVariable UUID id) {
        return ticketDraftService.get(id);
    }

    @Operation(summary = "Approve a draft as written, or with the agent's edits, and send it")
    @PostMapping("/{id}/approve")
    public DraftResponseDto approve(@PathVariable UUID id, @Valid @RequestBody ApproveDraftRequestDto request) {
        return ticketDraftService.approve(id, request);
    }

    @PostMapping("/{id}/reject")
    public DraftResponseDto reject(@PathVariable UUID id, @Valid @RequestBody RejectDraftRequestDto request) {
        return ticketDraftService.reject(id, request);
    }
}

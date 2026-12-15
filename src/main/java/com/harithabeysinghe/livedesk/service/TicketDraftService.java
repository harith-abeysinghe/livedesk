package com.harithabeysinghe.livedesk.service;

import com.harithabeysinghe.livedesk.dto.ApproveDraftRequestDto;
import com.harithabeysinghe.livedesk.dto.DraftResponseDto;
import com.harithabeysinghe.livedesk.dto.RejectDraftRequestDto;
import com.harithabeysinghe.livedesk.dto.TicketChangeDto;
import com.harithabeysinghe.livedesk.entity.DraftStatus;

import java.util.List;
import java.util.UUID;

/** The human-in-the-loop queue: AI drafts in, agent decisions out. */
public interface TicketDraftService {

    /** Drafts a reply for a newly opened ticket. Safe to call again for the same ticket (one draft per ticket). */
    void draftReplyForTicket(TicketChangeDto ticket);

    List<DraftResponseDto> list(DraftStatus status);

    DraftResponseDto get(UUID id);

    /** Sends the draft (or the agent's edited text) back to the shop as the ticket's reply. */
    DraftResponseDto approve(UUID id, ApproveDraftRequestDto request);

    DraftResponseDto reject(UUID id, RejectDraftRequestDto request);
}

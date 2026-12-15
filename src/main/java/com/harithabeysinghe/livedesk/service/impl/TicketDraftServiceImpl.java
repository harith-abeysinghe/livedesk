package com.harithabeysinghe.livedesk.service.impl;

import com.harithabeysinghe.livedesk.dto.ApproveDraftRequestDto;
import com.harithabeysinghe.livedesk.dto.CopilotAnswerDto;
import com.harithabeysinghe.livedesk.dto.DraftResponseDto;
import com.harithabeysinghe.livedesk.dto.RejectDraftRequestDto;
import com.harithabeysinghe.livedesk.dto.TicketChangeDto;
import com.harithabeysinghe.livedesk.entity.DraftStatus;
import com.harithabeysinghe.livedesk.entity.ReplyDraft;
import com.harithabeysinghe.livedesk.entity.SupportTicket;
import com.harithabeysinghe.livedesk.exception.ConflictException;
import com.harithabeysinghe.livedesk.exception.NotFoundException;
import com.harithabeysinghe.livedesk.repository.ReplyDraftRepository;
import com.harithabeysinghe.livedesk.service.CopilotService;
import com.harithabeysinghe.livedesk.service.ShopService;
import com.harithabeysinghe.livedesk.service.TicketDraftService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TicketDraftServiceImpl implements TicketDraftService {

    /** Inserts and the initial snapshot; updates to a ticket (e.g. ANSWERED) don't need a new draft. */
    private static final Set<String> NEW_TICKET_OPS = Set.of("c", "r");

    private final CopilotService copilotService;
    private final ShopService shopService;
    private final ReplyDraftRepository draftRepository;
    private final DraftMapper draftMapper;

    @Override
    public void draftReplyForTicket(TicketChangeDto ticket) {
        if (ticket.isDelete() || !NEW_TICKET_OPS.contains(ticket.op())
                || !SupportTicket.STATUS_OPEN.equals(ticket.status())) {
            return;
        }
        if (draftRepository.existsByTicketId(ticket.id())) {
            log.debug("Ticket {} already has a draft", ticket.id());
            return;
        }

        // No transaction is held open during the model call: it can take several seconds.
        CopilotAnswerDto answer = copilotService.answer(ticket.customerId(), ticket.subject() + "\n\n" + ticket.body());

        ReplyDraft draft = new ReplyDraft();
        draft.setId(UUID.randomUUID());
        draft.setTicketId(ticket.id());
        draft.setCustomerId(ticket.customerId());
        draft.setSubject(ticket.subject());
        draft.setCustomerMessage(answer.redactedQuestion());
        draft.setDraftReply(answer.answer());
        draft.setStatus(DraftStatus.PENDING_APPROVAL);
        draft.setAiAvailable(answer.aiAvailable());
        draft.setConfidence(answer.confidence());
        draft.setNeedsHumanAttention(answer.needsHumanAttention());
        draft.setAttentionReason(answer.attentionReason());
        draft.setCitations(draftMapper.toJson(answer.citations()));
        draft.setToolCalls(draftMapper.toJson(answer.toolCalls()));
        draft.setGuardrailFlags(draftMapper.toJson(answer.guardrailFlags()));
        draft.setModel(answer.model());
        draft.setGenerationMs(answer.latencyMs());
        draft.setCreatedAt(Instant.now());
        try {
            draftRepository.saveAndFlush(draft);
            log.info("Drafted reply {} for ticket {} (AI: {}, confidence: {}, needs attention: {}) in {} ms",
                    draft.getId(), ticket.id(), answer.aiAvailable(), answer.confidence(), answer.needsHumanAttention(),
                    answer.latencyMs());
        } catch (DataIntegrityViolationException e) {
            // A redelivered event raced the first one: the unique ticket_id keeps a single draft.
            log.info("Ticket {} was drafted concurrently; keeping the existing draft", ticket.id());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<DraftResponseDto> list(DraftStatus status) {
        List<ReplyDraft> drafts = status == null
                ? draftRepository.findTop100ByOrderByCreatedAtDesc()
                : draftRepository.findByStatusOrderByCreatedAtAsc(status);
        return drafts.stream().map(draftMapper::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DraftResponseDto get(UUID id) {
        return draftMapper.toDto(find(id));
    }

    @Override
    @Transactional
    public DraftResponseDto approve(UUID id, ApproveDraftRequestDto request) {
        ReplyDraft draft = findPending(id);
        boolean edited = request.editedReply() != null && !request.editedReply().isBlank()
                && !request.editedReply().strip().equals(draft.getDraftReply());
        String finalReply = edited ? request.editedReply().strip() : draft.getDraftReply();
        if (finalReply == null || finalReply.isBlank()) {
            throw new ConflictException("This draft has no AI text; send the reply as editedReply.");
        }
        // Same database and transaction as the draft update: the reply is recorded exactly when the draft is marked sent.
        shopService.recordReply(draft.getTicketId(), finalReply, request.reviewer().strip());
        draft.setFinalReply(finalReply);
        draft.setEdited(edited);
        draft.setStatus(DraftStatus.SENT);
        draft.setReviewedBy(request.reviewer().strip());
        draft.setReviewedAt(Instant.now());
        log.info("Draft {} approved by {}{}", id, draft.getReviewedBy(), edited ? " with edits" : "");
        return draftMapper.toDto(draftRepository.saveAndFlush(draft));
    }

    @Override
    @Transactional
    public DraftResponseDto reject(UUID id, RejectDraftRequestDto request) {
        ReplyDraft draft = findPending(id);
        draft.setStatus(DraftStatus.REJECTED);
        draft.setReviewedBy(request.reviewer().strip());
        draft.setReviewNote(request.reason().strip());
        draft.setReviewedAt(Instant.now());
        log.info("Draft {} rejected by {}", id, draft.getReviewedBy());
        return draftMapper.toDto(draftRepository.saveAndFlush(draft));
    }

    private ReplyDraft find(UUID id) {
        return draftRepository.findById(id).orElseThrow(() -> new NotFoundException("Draft " + id + " not found"));
    }

    private ReplyDraft findPending(UUID id) {
        ReplyDraft draft = find(id);
        if (draft.getStatus() != DraftStatus.PENDING_APPROVAL) {
            throw new ConflictException("Draft " + id + " was already " + draft.getStatus().name().toLowerCase());
        }
        return draft;
    }
}

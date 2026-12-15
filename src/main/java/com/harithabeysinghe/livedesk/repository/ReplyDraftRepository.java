package com.harithabeysinghe.livedesk.repository;

import com.harithabeysinghe.livedesk.entity.DraftStatus;
import com.harithabeysinghe.livedesk.entity.ReplyDraft;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ReplyDraftRepository extends JpaRepository<ReplyDraft, UUID> {

    boolean existsByTicketId(Long ticketId);

    List<ReplyDraft> findByStatusOrderByCreatedAtAsc(DraftStatus status);

    List<ReplyDraft> findTop100ByOrderByCreatedAtDesc();
}

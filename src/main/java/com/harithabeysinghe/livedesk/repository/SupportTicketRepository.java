package com.harithabeysinghe.livedesk.repository;

import com.harithabeysinghe.livedesk.entity.SupportTicket;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SupportTicketRepository extends JpaRepository<SupportTicket, Long> {
}

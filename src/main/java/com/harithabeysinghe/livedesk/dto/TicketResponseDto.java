package com.harithabeysinghe.livedesk.dto;

import java.time.Instant;

public record TicketResponseDto(long id, long customerId, String subject, String status, Instant createdAt) {
}

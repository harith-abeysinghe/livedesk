package com.harithabeysinghe.livedesk.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the order tools return to Claude: only the fields a support reply needs. */
public record OrderToolViewDto(String orderId,
                               String status,
                               BigDecimal total,
                               String currency,
                               String carrier,
                               String trackingNumber,
                               Instant expectedDelivery,
                               Instant deliveredAt,
                               Instant lastUpdated) {
}

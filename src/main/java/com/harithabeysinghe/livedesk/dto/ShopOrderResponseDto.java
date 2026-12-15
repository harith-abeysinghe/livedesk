package com.harithabeysinghe.livedesk.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record ShopOrderResponseDto(String id,
                                   long customerId,
                                   String status,
                                   BigDecimal totalAmount,
                                   String currency,
                                   String carrier,
                                   String trackingNumber,
                                   Instant expectedDelivery,
                                   Instant deliveredAt,
                                   Instant updatedAt) {
}

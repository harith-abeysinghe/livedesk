package com.harithabeysinghe.livedesk.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/** Changes an order in the shop database, the way the shop's own back office would. */
public record UpdateOrderStatusRequestDto(
        @NotBlank @Pattern(regexp = "PROCESSING|SHIPPED|OUT_FOR_DELIVERY|DELIVERED|CANCELLED|RETURNED") String status,
        @Size(max = 40) String carrier,
        @Size(max = 60) String trackingNumber,
        Instant expectedDelivery) {
}

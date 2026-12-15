package com.harithabeysinghe.livedesk.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

/** LiveDesk's CDC copy of a shop order: what the copilot's order tools read. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "order_snapshot")
public class OrderSnapshot {

    @Id
    @Column(name = "order_id")
    private String orderId;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(nullable = false)
    private String status;

    @Column(name = "total_amount", nullable = false)
    private BigDecimal totalAmount;

    @Column(nullable = false, columnDefinition = "bpchar(3)")
    private String currency;

    private String carrier;

    @Column(name = "tracking_number")
    private String trackingNumber;

    @Column(name = "expected_delivery")
    private Instant expectedDelivery;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @Column(name = "shop_updated_at")
    private Instant shopUpdatedAt;

    @Column(name = "source_ts_ms", nullable = false)
    private long sourceTsMs;

    @Column(name = "synced_at", nullable = false)
    private Instant syncedAt;
}

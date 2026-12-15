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

/** Shop-side order (source system). Changes reach LiveDesk only through Debezium. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "orders", schema = "shop")
public class ShopOrder {

    @Id
    private String id;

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

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}

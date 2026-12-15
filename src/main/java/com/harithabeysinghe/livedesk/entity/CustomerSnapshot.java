package com.harithabeysinghe.livedesk.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** LiveDesk's CDC copy of a customer. Email and phone are excluded at the connector, so they never arrive. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "customer_snapshot")
public class CustomerSnapshot {

    @Id
    @Column(name = "customer_id")
    private Long customerId;

    @Column(name = "first_name", nullable = false)
    private String firstName;

    @Column(name = "source_ts_ms", nullable = false)
    private long sourceTsMs;

    @Column(name = "synced_at", nullable = false)
    private Instant syncedAt;
}

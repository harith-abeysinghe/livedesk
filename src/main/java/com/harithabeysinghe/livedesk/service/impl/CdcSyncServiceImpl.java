package com.harithabeysinghe.livedesk.service.impl;

import com.harithabeysinghe.livedesk.dto.CustomerChangeDto;
import com.harithabeysinghe.livedesk.dto.OrderChangeDto;
import com.harithabeysinghe.livedesk.entity.CustomerSnapshot;
import com.harithabeysinghe.livedesk.entity.OrderSnapshot;
import com.harithabeysinghe.livedesk.repository.CustomerSnapshotRepository;
import com.harithabeysinghe.livedesk.repository.OrderSnapshotRepository;
import com.harithabeysinghe.livedesk.service.CdcSyncService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class CdcSyncServiceImpl implements CdcSyncService {

    private final CustomerSnapshotRepository customerSnapshotRepository;
    private final OrderSnapshotRepository orderSnapshotRepository;

    @Override
    @Transactional
    public void applyCustomerChange(CustomerChangeDto change) {
        Optional<CustomerSnapshot> existing = customerSnapshotRepository.findById(change.id());
        if (existing.isPresent() && existing.get().getSourceTsMs() > change.sourceTsOrZero()) {
            log.debug("Skipping stale customer event for {}", change.id());
            return;
        }
        if (change.isDelete()) {
            existing.ifPresent(customerSnapshotRepository::delete);
            log.info("Customer {} deleted in shop; removed snapshot", change.id());
            return;
        }
        CustomerSnapshot snapshot = existing.orElseGet(CustomerSnapshot::new);
        snapshot.setCustomerId(change.id());
        snapshot.setFirstName(change.firstName());
        snapshot.setSourceTsMs(change.sourceTsOrZero());
        snapshot.setSyncedAt(Instant.now());
        customerSnapshotRepository.save(snapshot);
    }

    @Override
    @Transactional
    public void applyOrderChange(OrderChangeDto change) {
        Optional<OrderSnapshot> existing = orderSnapshotRepository.findById(change.id());
        if (existing.isPresent() && existing.get().getSourceTsMs() > change.sourceTsOrZero()) {
            log.debug("Skipping stale order event for {}", change.id());
            return;
        }
        if (change.isDelete()) {
            existing.ifPresent(orderSnapshotRepository::delete);
            log.info("Order {} deleted in shop; removed snapshot", change.id());
            return;
        }
        OrderSnapshot snapshot = existing.orElseGet(OrderSnapshot::new);
        String previousStatus = snapshot.getStatus();
        snapshot.setOrderId(change.id());
        snapshot.setCustomerId(change.customerId());
        snapshot.setStatus(change.status());
        snapshot.setTotalAmount(change.totalAmount());
        snapshot.setCurrency(change.currency());
        snapshot.setCarrier(change.carrier());
        snapshot.setTrackingNumber(change.trackingNumber());
        snapshot.setExpectedDelivery(change.expectedDelivery());
        snapshot.setDeliveredAt(change.deliveredAt());
        snapshot.setShopUpdatedAt(change.updatedAt());
        snapshot.setSourceTsMs(change.sourceTsOrZero());
        snapshot.setSyncedAt(Instant.now());
        orderSnapshotRepository.save(snapshot);
        if (previousStatus != null && !previousStatus.equals(change.status())) {
            log.info("Order {} status {} -> {} (synced from CDC)", change.id(), previousStatus, change.status());
        }
    }
}

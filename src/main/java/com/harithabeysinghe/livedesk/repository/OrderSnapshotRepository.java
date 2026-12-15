package com.harithabeysinghe.livedesk.repository;

import com.harithabeysinghe.livedesk.entity.OrderSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrderSnapshotRepository extends JpaRepository<OrderSnapshot, String> {

    Optional<OrderSnapshot> findByOrderIdAndCustomerId(String orderId, Long customerId);

    List<OrderSnapshot> findTop10ByCustomerIdOrderByShopUpdatedAtDesc(Long customerId);
}

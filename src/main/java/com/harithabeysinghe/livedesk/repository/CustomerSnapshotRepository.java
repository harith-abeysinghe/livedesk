package com.harithabeysinghe.livedesk.repository;

import com.harithabeysinghe.livedesk.entity.CustomerSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerSnapshotRepository extends JpaRepository<CustomerSnapshot, Long> {
}

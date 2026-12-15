package com.harithabeysinghe.livedesk.repository;

import com.harithabeysinghe.livedesk.entity.ShopOrder;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShopOrderRepository extends JpaRepository<ShopOrder, String> {
}

package com.harithabeysinghe.livedesk.repository;

import com.harithabeysinghe.livedesk.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
}

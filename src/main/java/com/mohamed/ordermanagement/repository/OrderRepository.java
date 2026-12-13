package com.mohamed.ordermanagement.repository;

import com.mohamed.ordermanagement.domain.order.Order;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, UUID> {
}

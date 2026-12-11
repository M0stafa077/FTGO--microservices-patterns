package com.ftgo.orderservice.order;

import com.ftgo.orderservice.order.entities.Order;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

interface OrderRepository extends JpaRepository<Order, UUID> {
  @Override
  @EntityGraph(attributePaths = "lineItems")
  Optional<Order> findById(UUID id);
}

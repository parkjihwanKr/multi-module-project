package com.memecommerce.order.domain.repository;

import com.memecommerce.order.domain.entity.Order;
import java.util.Optional;

public interface OrderRepositoryV1 {
  void createOne(Order order);
  Optional<Order> findById(String id);
  Order markPaid(Order order);
}

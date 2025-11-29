package com.memecommerce.order.domain.repository;

import com.memecommerce.order.domain.entity.Order;
import java.util.Optional;
import software.amazon.awssdk.annotations.NotNull;

public interface OrderRepositoryV1 {
  void prepare(Order order);
  Optional<Order> findByIdempotencyKey(String key);
  void updateOnCreate(Order order);
  Optional<Order> findById(String id);
  Order markPaid(Order order);
}

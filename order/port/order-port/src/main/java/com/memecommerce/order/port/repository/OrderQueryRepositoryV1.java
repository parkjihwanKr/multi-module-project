package com.memecommerce.order.port.repository;

import com.memecommerce.order.domain.entity.Order;
import java.util.Optional;

public interface OrderQueryRepositoryV1 {
  Optional<Order> existingOrderOpt(String productId, String orderedSub);
  Optional<Order> findById(String id);
  Optional<Order> findByIdempotencyKey(String idempotencyKey);
}

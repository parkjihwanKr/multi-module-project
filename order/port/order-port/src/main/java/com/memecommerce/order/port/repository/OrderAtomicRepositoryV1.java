package com.memecommerce.order.port.repository;

import com.memecommerce.order.domain.entity.Order;
import java.util.Optional;

public interface OrderAtomicRepositoryV1 {
  Optional<Order> findById(String id);
  Optional<Order> findByIdempotencyKey(String idempotencyKey);
  Order updatePaidStatus(String orderId);
}

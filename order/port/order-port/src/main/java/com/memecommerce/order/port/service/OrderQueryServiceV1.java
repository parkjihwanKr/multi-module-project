package com.memecommerce.order.port.service;

import com.memecommerce.order.domain.entity.Order;
import java.util.Optional;

public interface OrderQueryServiceV1 {
  Optional<Order> findPrepareByProductIdAndSub(String productId, String orderedSub);
  Order findByIdAndSub(String id, String sub);
  Order findById(String id);
}

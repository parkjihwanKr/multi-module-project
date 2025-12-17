package com.memecommerce.order.port.repository;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.domain.entity.Order;
import java.util.Optional;

public interface OrderRepositoryV1 {
  void prepare(Order order);
  Optional<Order> findByIdempotencyKey(String key);
  Order updateOnCreate(Order order);
  Optional<Order> findById(String id);
  Order markPaid(Order order);
  Order markCancelled(Order order);
  PageResult<Order> findMyOrderPage(
      String orderedNickname, String status, PageRequest pageRequest);
}

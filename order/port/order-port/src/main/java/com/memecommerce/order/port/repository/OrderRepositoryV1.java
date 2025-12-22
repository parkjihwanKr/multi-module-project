package com.memecommerce.order.port.repository;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.domain.entity.Order;
import java.util.Optional;

public interface OrderRepositoryV1 {
  Optional<Order> existingOrderOpt(
      String productId, String orderedNickname);
  void prepare(Order order);
  void prepareAndDeleteExisting(Order cur, String deleteId);
  Optional<Order> findByIdempotencyKey(String key);
  Order updateOnCreate(Order order);
  Optional<Order> findById(String id);
  Order markPaid(Order order);
  Order markCancelled(Order order);
  PageResult<Order> findMyOrderPage(
      String orderedNickname, String status, PageRequest pageRequest);
}

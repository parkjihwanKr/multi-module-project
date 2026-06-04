package com.memecommerce.order.port.repository;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.domain.entity.Order;
import java.util.Optional;
import java.time.Instant;

public interface OrderQueryRepositoryV1 {
  Optional<Order> existingOrderOpt(String productId, String orderedSub);
  Optional<Order> findById(String id);
  Optional<Order> findByIdempotencyKey(String idempotencyKey);
  PageResult<Order> findMyOrderPage(String orderedSub, String status, PageRequest pageRequest);
  PageResult<Order> findMyProductOrderPage(
      String productOwnerSub, String status, PageRequest pageRequest);
  long countPaidByProductIdUntil(String productId, Instant paidUntil);
}

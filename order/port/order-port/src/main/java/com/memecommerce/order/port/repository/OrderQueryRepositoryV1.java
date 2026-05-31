package com.memecommerce.order.port.repository;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.domain.entity.Order;
import java.util.Optional;

public interface OrderQueryRepositoryV1 {
  Optional<Order> existingOrderOpt(String productId, String orderedSub);
  Optional<Order> findById(String id);
  Optional<Order> findByIdempotencyKey(String idempotencyKey);
  PageResult<Order> findMyOrderPage(String orderedSub, String status, PageRequest<G> pageRequest);
  PageResult<Order> findMyProductOrderPage(
      String productOwnerSub, String status, PageRequest<G> pageRequest);
}

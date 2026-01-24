package com.memecommerce.order.port.service;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.spec.OrderSpec;
import com.memecommerce.order.port.dto.PrepareOrderPortResult;
import java.util.Optional;

public interface OrderServiceV1 {
  PrepareOrderPortResult prepare(OrderSpec.Prepare spec);
  Order createOne(OrderSpec.Create spec);
  Order findByIdAndValidIdempotencyKey(String orderId, String idempotencyKey);
  Order findById(String id);
  void markPaid(OrderSpec.Payment orderPaymentSpec);
  void markCancelled(String id, String reason);
  Order cancelOne(OrderSpec.Cancel spec);
  PageResult<Order> getMyOrderPage(
      String orderedSub, String status, PageRequest pageRequest);
  void softDeleteOrRestore(String orderId, String sub, boolean isDeleted);
  Order findByIdAndSub(String id, String sub);
  PageResult<Order> getMyProductOrderPage(
      String productOwnerSub, String status, PageRequest pageRequest);
  Optional<Order> getOrderOpt(String productId, String orderedSub);
  Optional<Order> findPrepareByProductIdAndSub(String productId, String orderedSub);
  Optional<Order> getPrepareOrderOpt(String orderId);
  Order getPrepareOrderById(String orderId, String orderSub);
  Order findValidOrder(
      String orderId, String idempotencyKey, String orderSub);
}

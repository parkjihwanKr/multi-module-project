package com.memecommerce.order.port.service;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.spec.OrderSpec;

public interface OrderServiceV1 {
  Order prepare(String productId, String orderedNickname);
  Order prepare(String productId, String orderedNickname, boolean overwriteExisting);
  Order createOne(OrderSpec.Create spec);
  Order findByIdAndValidIdempotencyKey(String orderId, String idempotencyKey);
  Order findById(String id);
  void markPaid(OrderSpec.Payment orderPaymentSpec);
  void markCancelled(String id, String reason);
  Order cancelOne(OrderSpec.Cancel spec);
  PageResult<Order> getMyOrderPage(
      String orderNickname, String status, PageRequest pageRequest);
}

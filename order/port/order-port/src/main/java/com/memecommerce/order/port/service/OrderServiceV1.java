package com.memecommerce.order.port.service;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.domain.converter.OrderCancelSpec;
import com.memecommerce.order.domain.converter.OrderCreateSpec;
import com.memecommerce.order.domain.converter.OrderPaymentSpec;
import com.memecommerce.order.domain.entity.Order;

public interface OrderServiceV1 {
  Order prepare(String productId);
  Order createOne(OrderCreateSpec spec);
  Order findByIdAndValidIdempotencyKey(String orderId, String idempotencyKey);
  Order findById(String id);
  void markPaid(OrderPaymentSpec orderPaymentSpec);
  void markCancelled(String id, String reason);
  Order cancelOne(OrderCancelSpec spec);
  PageResult<Order> getMyOrderPage(
      String orderNickname, String status, PageRequest pageRequest);
}

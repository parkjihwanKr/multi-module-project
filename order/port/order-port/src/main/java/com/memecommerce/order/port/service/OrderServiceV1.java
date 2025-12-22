package com.memecommerce.order.port.service;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.dto.PrepareOrderResult;
import com.memecommerce.order.port.spec.OrderSpec;
import java.math.BigDecimal;

public interface OrderServiceV1 {
  PrepareOrderResult prepare(
      String productId, String orderedNickname,
      BigDecimal productPrice, Long productQuantity);
  PrepareOrderResult prepare(
      String productId, String orderedNickname, boolean overwriteExisting,
      BigDecimal productPrice, Long productQuantity);
  Order createOne(OrderSpec.Create spec);
  Order findByIdAndValidIdempotencyKey(String orderId, String idempotencyKey);
  Order findById(String id);
  void markPaid(OrderSpec.Payment orderPaymentSpec);
  void markCancelled(String id, String reason);
  Order cancelOne(OrderSpec.Cancel spec);
  PageResult<Order> getMyOrderPage(
      String orderNickname, String status, PageRequest pageRequest);
}

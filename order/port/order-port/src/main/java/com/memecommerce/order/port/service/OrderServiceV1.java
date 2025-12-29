package com.memecommerce.order.port.service;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.dto.PrepareOrderResult;
import com.memecommerce.order.port.spec.OrderSpec;
import java.math.BigDecimal;
import software.amazon.awssdk.services.dynamodb.endpoints.internal.Value.Str;

public interface OrderServiceV1 {
  PrepareOrderResult prepare(
      String productId, String orderedSub,
      BigDecimal productPrice, Long orderedProductQuantity);
  PrepareOrderResult prepare(
      String productId, String orderedSub, boolean overwriteExisting,
      BigDecimal productPrice, Long orderedProductQuantity);
  Order createOne(OrderSpec.Create spec);
  Order findByIdAndValidIdempotencyKey(String orderId, String idempotencyKey);
  Order findById(String id);
  void markPaid(OrderSpec.Payment orderPaymentSpec);
  void markCancelled(String id, String reason);
  Order cancelOne(OrderSpec.Cancel spec);
  PageResult<Order> getMyOrderPage(
      String orderedSub, String status, PageRequest pageRequest);
  void softDeleteOrRestore(String orderId, String nickname, boolean isDeleted);
  Order findByIdAndSub(String id, String sub);
  PageResult<Order> getMyProductOrderPage(
      String productOwnerSub, String status, PageRequest pageRequest);
}

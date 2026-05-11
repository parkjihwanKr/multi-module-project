package com.memecommerce.order.port.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.query.GetMyOrderPageQuery;
import com.memecommerce.order.port.usecase.query.GetMyProductOrderPageQuery;
import com.memecommerce.order.port.usecase.query.GetValidOrderQuery;
import java.util.Optional;

public interface OrderQueryServiceV1 {
  Optional<Order> findPendingOrderByProductIdAndOrderedSub(String productId, String orderedSub);
  Order getPrepareOrderByIdAndOrderedSub(String id, String orderedSub);
  Order getPayableOrderByIdAndIdempotencyKey(String orderId, String idempotencyKey);
  Order getById(String id);
  Order getOwnedPayableOrder(GetValidOrderQuery query);
  Order getRefundingOrderById(String id);
  PageResult<Order> getMyProductOrderPage(GetMyProductOrderPageQuery query);
  PageResult<Order> getMyOrderPage(GetMyOrderPageQuery query);
  Order getByIdemKey(String idemKey);
}

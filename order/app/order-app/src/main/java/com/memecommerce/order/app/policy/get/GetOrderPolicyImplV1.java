package com.memecommerce.order.app.policy.get;

import com.memecommerce.order.app.plan.GetOrderPlan;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.usecase.request.GetOrderRequest;

/** 조회 가능한 주문인지 식별자와 소유자를 기준으로 검증한다. */
public class GetOrderPolicyImplV1 implements GetOrderPolicyV1 {

  @Override
  public GetOrderPlan plan(GetOrderRequest request, Order order) {
    if (!request.getSub().equals(order.getOrderedSub()))
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDERED_SUB);
    if (!order.getId().equals(request.getId()))
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDER_ID);
    return GetOrderPlan.of(order.getId(), order.getOrderedSub());
  }
}

package com.memecommerce.order.app.policy.get;

import com.memecommerce.order.app.plan.GetOrderPlan;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.request.GetOrderRequest;

/** 조회 요청에 대한 접근 가능 여부를 검증한다. */
public interface GetOrderPolicyV1 {
  GetOrderPlan plan(GetOrderRequest request, Order order);
}

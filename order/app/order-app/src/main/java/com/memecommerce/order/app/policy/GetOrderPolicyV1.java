package com.memecommerce.order.app.policy;

import com.memecommerce.order.app.plan.GetOrderPlan;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.request.GetOrderRequest;

public interface GetOrderPolicyV1 {
  GetOrderPlan plan(GetOrderRequest request, Order order);
}

package com.memecommerce.order.app.query.policy;

import com.memecommerce.order.app.query.plan.GetOrderPlan;
import com.memecommerce.order.contract.usecase.request.GetOrderRequest;
import com.memecommerce.order.domain.entity.Order;

public interface GetOrderPolicyV1 {
  GetOrderPlan plan(GetOrderRequest request, Order order);
}

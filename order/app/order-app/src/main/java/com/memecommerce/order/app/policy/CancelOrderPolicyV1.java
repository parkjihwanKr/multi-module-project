package com.memecommerce.order.app.policy;

import com.memecommerce.order.app.plan.CancelOrderPlan;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.general.request.CancelOrderRequest;

public interface CancelOrderPolicyV1 {
  CancelOrderPlan plan(CancelOrderRequest cmd, Order order);
}

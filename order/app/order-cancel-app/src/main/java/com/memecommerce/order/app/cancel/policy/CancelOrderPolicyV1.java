package com.memecommerce.order.app.cancel.policy;

import com.memecommerce.order.app.cancel.plan.CancelOrderPlan;
import com.memecommerce.order.contract.usecase.request.CancelOrderRequest;
import com.memecommerce.order.domain.entity.Order;

public interface CancelOrderPolicyV1 {
  CancelOrderPlan plan(CancelOrderRequest cmd, Order order);
}

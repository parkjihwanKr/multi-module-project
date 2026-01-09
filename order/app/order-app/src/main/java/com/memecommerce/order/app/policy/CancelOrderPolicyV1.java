package com.memecommerce.order.app.policy;

import com.memecommerce.order.app.plan.CancelOrderPlan;
import com.memecommerce.order.app.usecase.command.CancelOrderCommand;
import com.memecommerce.order.domain.entity.Order;

public interface CancelOrderPolicyV1 {
  CancelOrderPlan plan(CancelOrderCommand cmd, Order order);
}

package com.memecommerce.order.app.policy;

import com.memecommerce.order.app.plan.CancelOrderPlan;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.general.command.CancelOrderCommand;

public interface CancelOrderPolicyV1 {
  CancelOrderPlan plan(CancelOrderCommand cmd, Order order);
}

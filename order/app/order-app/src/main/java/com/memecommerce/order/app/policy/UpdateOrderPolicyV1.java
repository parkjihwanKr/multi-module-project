package com.memecommerce.order.app.policy;

import com.memecommerce.order.app.plan.UpdateOrderPlan;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.port.usecase.general.command.UpdateOrderCommand;
import com.memecommerce.product.port.snapshot.ProductSnapshot;

public interface UpdateOrderPolicyV1 {
  UpdateOrderPlan plan(
      UpdateOrderCommand command, Order order, ProductSnapshot productSnapshot);
}

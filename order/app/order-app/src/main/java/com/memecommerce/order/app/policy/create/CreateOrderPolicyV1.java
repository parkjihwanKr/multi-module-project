package com.memecommerce.order.app.policy.create;

import com.memecommerce.order.app.plan.CreateOrderPlan;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.general.command.CreateOrderCommand;
import com.memecommerce.product.port.export.snapshot.ProductSnapshot;
import java.util.Optional;

public interface CreateOrderPolicyV1 {
  CreateOrderPlan plan(
      CreateOrderCommand cmd, ProductSnapshot snapshot, Optional<Order> existingOrderOpt);
}

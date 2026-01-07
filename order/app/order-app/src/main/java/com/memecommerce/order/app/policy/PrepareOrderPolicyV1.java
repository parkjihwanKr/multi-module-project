package com.memecommerce.order.app.policy;

import com.memecommerce.order.app.plan.PrepareOrderPlan;
import com.memecommerce.order.app.usecase.command.PrepareOrderCommand;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.user.port.snapshot.UserSnapshot;
import java.util.Optional;

public interface PrepareOrderPolicyV1 {
  PrepareOrderPlan plan(
      PrepareOrderCommand cmd, ProductSnapshot snapshot,
      Optional<Order> existingOrderOpt, UserSnapshot userSnapshot);
}

package com.memecommerce.order.app.policy.create;

import com.memecommerce.order.app.plan.CreateOrderPlan;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.general.command.CreateOrderCommand;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import java.util.Optional;

/** ?앹꽦 ?붿껌???꾨찓??泥섎━ 怨꾪쉷?쇰줈 蹂?섑븳?? */
public interface CreateOrderPolicyV1 {
  CreateOrderPlan plan(
      CreateOrderCommand cmd, ProductSnapshot snapshot, Optional<Order> existingOrderOpt);
}

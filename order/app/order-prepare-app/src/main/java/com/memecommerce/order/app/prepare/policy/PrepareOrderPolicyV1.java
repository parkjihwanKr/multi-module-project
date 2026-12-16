package com.memecommerce.order.app.prepare.policy;

import com.memecommerce.order.app.prepare.ItemTargetSnapshot;
import com.memecommerce.order.app.prepare.plan.PrepareOrderPlan;
import com.memecommerce.order.contract.usecase.request.PrepareOrderRequest;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.user.port.export.snapshot.UserSnapshot;
import java.util.Optional;

public interface PrepareOrderPolicyV1 {
  PrepareOrderPlan plan(
      PrepareOrderRequest cmd,
      ItemTargetSnapshot snapshot,
      Optional<Order> order,
      UserSnapshot userSnapshot);
}

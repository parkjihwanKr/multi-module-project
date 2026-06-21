package com.memecommerce.order.app.policy.prepare;

import com.memecommerce.order.app.plan.PrepareOrderPlan;
import com.memecommerce.order.app.support.ItemTargetSnapshot;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.request.PrepareOrderRequest;
import com.memecommerce.user.contract.snapshot.UserSnapshot;
import java.util.Optional;

/** 以鍮??붿껌???꾨찓??泥섎━ 怨꾪쉷?쇰줈 蹂?섑븳?? */
public interface PrepareOrderPolicyV1 {
  PrepareOrderPlan plan(
      PrepareOrderRequest cmd, ItemTargetSnapshot snapshot,
      Optional<Order> order, UserSnapshot userSnapshot);
}

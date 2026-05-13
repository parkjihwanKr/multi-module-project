package com.memecommerce.order.app.policy.prepare;

import com.memecommerce.order.app.plan.PrepareOrderPlan;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.general.request.PrepareOrderRequest;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.user.port.snapshot.UserSnapshot;
import java.util.Optional;

/** 준비 요청을 도메인 처리 계획으로 변환한다. */
public interface PrepareOrderPolicyV1 {
  PrepareOrderPlan plan(
      PrepareOrderRequest cmd, ProductSnapshot snapshot,
      Optional<Order> order, UserSnapshot userSnapshot);
}

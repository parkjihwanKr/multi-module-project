package com.memecommerce.order.app.policy.patch;

import com.memecommerce.order.app.plan.PatchOrderPlan;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.general.request.PatchOrderRequest;
import com.memecommerce.product.port.snapshot.ProductSnapshot;

/** 수정 요청을 도메인 처리 계획으로 변환한다. */
public interface PatchOrderPolicyV1 {
  PatchOrderPlan plan(
      PatchOrderRequest command, Order order, ProductSnapshot productSnapshot);
}

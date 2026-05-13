package com.memecommerce.order.app.policy.refund;

import com.memecommerce.order.app.plan.RefundOrderPlan;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.general.request.RefundOrderRequest;
import com.memecommerce.product.port.snapshot.ProductSnapshot;

/** 환불 요청을 도메인 처리 계획으로 변환한다. */
public interface RefundOrderPolicyV1 {
  RefundOrderPlan plan(
      RefundOrderRequest cmd, Order order, ProductSnapshot productSnapshot);
}

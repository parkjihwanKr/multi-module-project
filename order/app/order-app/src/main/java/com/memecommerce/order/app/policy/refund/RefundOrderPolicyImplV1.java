package com.memecommerce.order.app.policy.refund;

import com.memecommerce.order.app.plan.RefundOrderPlan;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.general.request.RefundOrderRequest;
import com.memecommerce.product.port.snapshot.ProductSnapshot;

/** 환불 요청을 검증하고 환불 처리 계획을 만든다. */
public class RefundOrderPolicyImplV1 implements RefundOrderPolicyV1 {

  @Override
  public RefundOrderPlan plan(
      RefundOrderRequest cmd, Order order, ProductSnapshot productSnapshot) {
    return null;
  }
}

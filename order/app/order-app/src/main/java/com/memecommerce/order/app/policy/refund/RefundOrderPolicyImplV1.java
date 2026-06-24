package com.memecommerce.order.app.policy.refund;

import com.memecommerce.order.app.plan.RefundOrderPlan;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.request.RefundOrderRequest;
import com.memecommerce.product.port.export.snapshot.ProductSnapshot;

public class RefundOrderPolicyImplV1 implements RefundOrderPolicyV1 {

  @Override
  public RefundOrderPlan plan(
      RefundOrderRequest cmd, Order order, ProductSnapshot productSnapshot) {
    return null;
  }
}

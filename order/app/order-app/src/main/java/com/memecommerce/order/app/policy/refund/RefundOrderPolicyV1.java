package com.memecommerce.order.app.policy.refund;

import com.memecommerce.order.app.plan.RefundOrderPlan;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.request.RefundOrderRequest;
import com.memecommerce.product.port.export.snapshot.ProductSnapshot;

public interface RefundOrderPolicyV1 {
  RefundOrderPlan plan(
      RefundOrderRequest cmd, Order order, ProductSnapshot productSnapshot);
}

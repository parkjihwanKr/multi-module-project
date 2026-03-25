package com.memecommerce.order.app.policy;

import com.memecommerce.order.app.plan.RefundOrderPlan;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.general.request.RefundOrderRequest;
import com.memecommerce.product.port.snapshot.ProductSnapshot;

public interface RefundOrderPolicyV1 {
  RefundOrderPlan plan(
      RefundOrderRequest cmd, Order order, ProductSnapshot productSnapshot);
}

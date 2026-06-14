package com.memecommerce.order.app.policy.refund;

import com.memecommerce.order.app.plan.RefundOrderPlan;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.request.RefundOrderRequest;
import com.memecommerce.product.port.snapshot.ProductSnapshot;

/** ?섎텋 ?붿껌???꾨찓??泥섎━ 怨꾪쉷?쇰줈 蹂?섑븳?? */
public interface RefundOrderPolicyV1 {
  RefundOrderPlan plan(
      RefundOrderRequest cmd, Order order, ProductSnapshot productSnapshot);
}

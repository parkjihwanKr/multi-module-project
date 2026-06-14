package com.memecommerce.order.app.policy.refund;

import com.memecommerce.order.app.plan.RefundOrderPlan;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.request.RefundOrderRequest;
import com.memecommerce.product.port.snapshot.ProductSnapshot;

/** ?섎텋 ?붿껌??寃利앺븯怨??섎텋 泥섎━ 怨꾪쉷??留뚮뱺?? */
public class RefundOrderPolicyImplV1 implements RefundOrderPolicyV1 {

  @Override
  public RefundOrderPlan plan(
      RefundOrderRequest cmd, Order order, ProductSnapshot productSnapshot) {
    return null;
  }
}

package com.memecommerce.order.app.policy.cancel;

import com.memecommerce.order.app.plan.CancelOrderPlan;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.request.CancelOrderRequest;

/** 痍⑥냼 ?붿껌???꾨찓??泥섎━ 怨꾪쉷?쇰줈 蹂?섑븳?? */
public interface CancelOrderPolicyV1 {
  CancelOrderPlan plan(CancelOrderRequest cmd, Order order);
}

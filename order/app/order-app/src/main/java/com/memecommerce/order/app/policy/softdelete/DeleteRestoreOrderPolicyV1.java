package com.memecommerce.order.app.policy.softdelete;

import com.memecommerce.order.app.plan.DeleteRestoreOrderPlan;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.request.DeleteRestoreOrderRequest;

/** ??젣/蹂듦뎄 ?붿껌???꾨찓??泥섎━ 怨꾪쉷?쇰줈 蹂?섑븳?? */
public interface DeleteRestoreOrderPolicyV1 {
  DeleteRestoreOrderPlan plan(DeleteRestoreOrderRequest request, Order order);
}

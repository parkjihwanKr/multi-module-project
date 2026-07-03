package com.memecommerce.order.app.policy;

import com.memecommerce.order.app.plan.DeleteRestoreOrderPlan;
import com.memecommerce.order.contract.usecase.request.DeleteRestoreOrderRequest;
import com.memecommerce.order.domain.entity.Order;

public interface DeleteRestoreOrderPolicyV1 {
  DeleteRestoreOrderPlan plan(DeleteRestoreOrderRequest request, Order order);
}

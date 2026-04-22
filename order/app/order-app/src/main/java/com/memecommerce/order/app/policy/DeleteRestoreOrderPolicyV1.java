package com.memecommerce.order.app.policy;

import com.memecommerce.order.app.plan.DeleteRestoreOrderPlan;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.request.DeleteRestoreOrderRequest;

public interface DeleteRestoreOrderPolicyV1 {
  DeleteRestoreOrderPlan plan(DeleteRestoreOrderRequest request, Order order);
}

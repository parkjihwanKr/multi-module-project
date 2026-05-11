package com.memecommerce.order.app.policy.softdelete;

import com.memecommerce.order.app.plan.DeleteRestoreOrderPlan;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.request.DeleteRestoreOrderRequest;

/** 삭제/복구 요청을 도메인 처리 계획으로 변환한다. */
public interface DeleteRestoreOrderPolicyV1 {
  DeleteRestoreOrderPlan plan(DeleteRestoreOrderRequest request, Order order);
}

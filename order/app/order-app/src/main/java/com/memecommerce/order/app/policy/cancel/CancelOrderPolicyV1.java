package com.memecommerce.order.app.policy.cancel;

import com.memecommerce.order.app.plan.CancelOrderPlan;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.general.request.CancelOrderRequest;

/** 취소 요청을 도메인 처리 계획으로 변환한다. */
public interface CancelOrderPolicyV1 {
  CancelOrderPlan plan(CancelOrderRequest cmd, Order order);
}

package com.memecommerce.order.app.policy;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
/** 주문 애플리케이션 정책 묶음을 한 번에 전달할 때 사용한다. */
public class OrderPolicies {
  private final PrepareOrderPolicyV1 prepare;
  private final CreateOrderPolicyV1 create;
  private final CancelOrderPolicyV1 cancel;
  private final UpdateOrderPolicyV1 update;
  private final RefundOrderPolicyV1 refund;
  private final DeleteRestoreOrderPolicyV1 deleteRestore;
  private final GetOrderPolicyV1 get;
}

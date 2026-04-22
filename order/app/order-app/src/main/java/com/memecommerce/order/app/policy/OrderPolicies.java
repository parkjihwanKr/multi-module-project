package com.memecommerce.order.app.policy;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class OrderPolicies {
  private final PrepareOrderPolicyV1 prepare;
  private final CreateOrderPolicyV1 create;
  private final CancelOrderPolicyV1 cancel;
  private final UpdateOrderPolicyV1 update;
  private final RefundOrderPolicyV1 refund;
  private final CheckoutOrderPolicyV1 checkout;
  private final DeleteRestoreOrderPolicyV1 deleteRestore;
  private final GetOrderPolicyV1 get;
}

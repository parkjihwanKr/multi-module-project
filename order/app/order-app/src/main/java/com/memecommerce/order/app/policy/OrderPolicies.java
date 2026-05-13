package com.memecommerce.order.app.policy;

import com.memecommerce.order.app.policy.cancel.CancelOrderPolicyV1;
import com.memecommerce.order.app.policy.confirm.ConfirmOrderPaymentPolicyV1;
import com.memecommerce.order.app.policy.create.CreateOrderPolicyV1;
import com.memecommerce.order.app.policy.get.GetOrderPolicyV1;
import com.memecommerce.order.app.policy.patch.PatchOrderPolicyV1;
import com.memecommerce.order.app.policy.prepare.PrepareOrderPolicyV1;
import com.memecommerce.order.app.policy.refund.RefundOrderPolicyV1;
import com.memecommerce.order.app.policy.softdelete.DeleteRestoreOrderPolicyV1;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class OrderPolicies {
  private final PrepareOrderPolicyV1 prepare;
  private final CreateOrderPolicyV1 create;
  private final CancelOrderPolicyV1 cancel;
  private final PatchOrderPolicyV1 patch;
  private final RefundOrderPolicyV1 refund;
  private final DeleteRestoreOrderPolicyV1 deleteRestore;
  private final GetOrderPolicyV1 get;
  private final ConfirmOrderPaymentPolicyV1 confirmOrderPayment;
}

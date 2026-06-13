package com.memecommerce.order.app.policy;

import com.memecommerce.cart.port.usecase.snapshot.CartSnapshot;
import com.memecommerce.order.app.plan.CancelOrderPlan;
import com.memecommerce.order.app.plan.ConfirmOrderPaymentPlan;
import com.memecommerce.order.app.plan.CreateOrderPlan;
import com.memecommerce.order.app.plan.DeleteRestoreOrderPlan;
import com.memecommerce.order.app.plan.GetOrderPlan;
import com.memecommerce.order.app.plan.PatchOrderPlan;
import com.memecommerce.order.app.plan.PrepareOrderPlan;
import com.memecommerce.order.app.plan.RefundOrderPlan;
import com.memecommerce.order.app.policy.cancel.CancelOrderPolicyV1;
import com.memecommerce.order.app.policy.checkout.OrderCheckoutPolicyV1;
import com.memecommerce.order.app.policy.confirm.ConfirmOrderPaymentPolicyV1;
import com.memecommerce.order.app.policy.create.CreateOrderPolicyV1;
import com.memecommerce.order.app.policy.get.GetOrderPolicyV1;
import com.memecommerce.order.app.policy.patch.PatchOrderPolicyV1;
import com.memecommerce.order.app.policy.prepare.PrepareOrderPolicyV1;
import com.memecommerce.order.app.policy.refund.RefundOrderPolicyV1;
import com.memecommerce.order.app.policy.softdelete.DeleteRestoreOrderPolicyV1;
import com.memecommerce.order.app.support.ItemTargetSnapshot;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.checkout.CheckoutRecipient;
import com.memecommerce.order.port.usecase.checkout.request.CreateOrderFromCartRequest;
import com.memecommerce.order.port.usecase.general.command.CreateOrderCommand;
import com.memecommerce.order.port.usecase.request.CancelOrderRequest;
import com.memecommerce.order.port.usecase.request.PatchOrderRequest;
import com.memecommerce.order.port.usecase.request.PrepareOrderRequest;
import com.memecommerce.order.port.usecase.request.RefundOrderRequest;
import com.memecommerce.order.port.usecase.request.DeleteRestoreOrderRequest;
import com.memecommerce.order.port.usecase.request.GetOrderRequest;
import com.memecommerce.payment.port.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;
import com.memecommerce.user.port.snapshot.UserSnapshot;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class OrderPolicies {
  private final PrepareOrderPolicyV1 prepare;
  private final CreateOrderPolicyV1 create;
  private final CancelOrderPolicyV1 cancel;
  private final PatchOrderPolicyV1 patch;
  private final RefundOrderPolicyV1 refund;
  private final DeleteRestoreOrderPolicyV1 deleteRestore;
  private final GetOrderPolicyV1 get;
  private final ConfirmOrderPaymentPolicyV1 confirmOrderPayment;
  private final OrderCheckoutPolicyV1 checkout;

  public PrepareOrderPlan planPrepare(
      PrepareOrderRequest request,
      ItemTargetSnapshot productSnapshot,
      Optional<Order> existingOrderOpt,
      UserSnapshot userSnapshot) {
    return prepare.plan(request, productSnapshot, existingOrderOpt, userSnapshot);
  }

  public CreateOrderPlan planCreate(
      CreateOrderCommand command,
      ProductSnapshot productSnapshot,
      Optional<Order> existingOrderOpt) {
    return create.plan(command, productSnapshot, existingOrderOpt);
  }

  public CancelOrderPlan planCancel(CancelOrderRequest request, Order order) {
    return cancel.plan(request, order);
  }

  public PatchOrderPlan planPatch(
      PatchOrderRequest request,
      Order order,
      ProductSnapshot productSnapshot) {
    return patch.plan(request, order, productSnapshot);
  }

  public RefundOrderPlan planRefund(
      RefundOrderRequest request,
      Order order,
      ProductSnapshot productSnapshot) {
    return refund.plan(request, order, productSnapshot);
  }

  public DeleteRestoreOrderPlan planDeleteRestore(
      DeleteRestoreOrderRequest request,
      Order order) {
    return deleteRestore.plan(request, order);
  }

  public GetOrderPlan planGet(GetOrderRequest request, Order order) {
    return get.plan(request, order);
  }

  public ConfirmOrderPaymentPlan planConfirmPayment(
      Order order,
      ProductSnapshot productSnapshot,
      InventoryReservationSnapshot inventoryReservationSnapshot,
      PaymentSnapshot paymentSnapshot,
      ConfirmProviderResult providerConfirmResult) {
    return confirmOrderPayment.plan(
        order,
        productSnapshot,
        inventoryReservationSnapshot,
        paymentSnapshot,
        providerConfirmResult);
  }

  public CheckoutRecipient validateCheckout(
      CreateOrderFromCartRequest request,
      UserSnapshot userSnapshot,
      List<CartSnapshot> cartSnapshots) {
    return checkout.validateCheckout(request, userSnapshot, cartSnapshots);
  }
}

package com.memecommerce.order.app;

import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.order.app.plan.CheckoutOrderPlan;
import com.memecommerce.order.app.plan.CheckoutOrderPlan.StockAction;
import com.memecommerce.order.app.policy.CheckoutOrderPolicyV1;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.app.OrderCheckoutApplicationServiceV1;
import com.memecommerce.order.port.service.OrderCommandServiceV1;
import com.memecommerce.order.port.service.OrderQueryServiceV1;
import com.memecommerce.order.port.usecase.general.request.CheckoutOrderRequest;
import com.memecommerce.order.port.usecase.general.response.CheckoutOrderResponse;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.reservation.port.export.InventoryReservationCommandOutboundPortV1;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserSnapshot;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderCheckoutApplicationServiceImplV1 implements OrderCheckoutApplicationServiceV1 {
  private final CheckoutOrderPolicyV1 checkoutPolicy;
  private final OrderQueryServiceV1 orderQueryService;
  private final OrderCommandServiceV1 orderCommandService;
  private final OrderCompensateApplicationServiceImplV1 compensateApplicationService;
  private final UserQueryOutboundPortV1 userOutboundPort;
  private final ProductQueryOutboundPortV1 productQueryOutboundPort;
  private final InventoryReservationCommandOutboundPortV1 inventoryReservationCommandOutboundPort;
  private final InventoryCommandOutboundPortV1 inventoryCommandOutboundPort;

  @Override
  public CheckoutOrderResponse checkout(CheckoutOrderRequest request) {
    UserSnapshot userSnapshot = null;
    if (Boolean.TRUE.equals(request.getUseProfileShippingInfo())) {
      userSnapshot = userOutboundPort.getUserSnapshot(request.getOrderedSub());
    } else {
      userOutboundPort.validateUserOrThrow(request.getOrderedSub());
    }

    ProductSnapshot productSnapshot =
        productQueryOutboundPort.findOnSaleSnapshotById(request.getProductId());

    Optional<Order> existingOrderOpt =
        orderQueryService.findExistingPaymentPendingOrder(
            request.getProductId(), request.getOrderedSub());

    CheckoutOrderPlan plan =
        checkoutPolicy.plan(request, productSnapshot, existingOrderOpt, userSnapshot);

    boolean holdDone = false;
    boolean inventoryApplied = false;
    long appliedDelta = 0L;
    String productId = request.getProductId();
    InventoryReservationSnapshot inventoryReservationSnapshot = null;

    try {
      if (plan.getPrepareMode().name().equals("REUSE")) {
        inventoryReservationCommandOutboundPort.assertReusableTtl(
            productId, plan.getOrderCommand().getCurrentOrderId());
      }

      if (plan.getReservationCommand() != null) {
        inventoryReservationSnapshot =
            inventoryReservationCommandOutboundPort.hold(
                plan.getReservationCommand(), plan.getPrepareMode().name());
        holdDone = true;
      }

      if (plan.getStockAction() != StockAction.NONE) {
        applyInventoryDelta(productId, plan.getStockAction(), plan.getInventoryDelta());
        inventoryApplied = true;
        appliedDelta = plan.getInventoryDelta();
      }

      Order order = orderCommandService.prepareDraft(plan.getOrderCommand());

      Long ttl =
          inventoryReservationSnapshot == null ? null : inventoryReservationSnapshot.getTtl();
      return CheckoutOrderResponse.from(order, plan.getPrepareMode(), plan.isDuplicated(), ttl);

    } catch (Exception e) {
      compensateApplicationService.compensateCheckoutFailure(
          plan, request, productId, holdDone, inventoryApplied, appliedDelta);
      throw e;
    }
  }

  private void applyInventoryDelta(String productId, StockAction stockAction, long delta) {
    if (delta == 0L) {
      return;
    }

    if (stockAction == StockAction.INCREASE_RESERVED) {
      inventoryCommandOutboundPort.reserved(productId, delta);
      return;
    }

    if (stockAction == StockAction.DECREASE_RESERVED) {
      inventoryCommandOutboundPort.release(productId, delta);
    }
  }
}

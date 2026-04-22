package com.memecommerce.order.app;

import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.order.app.plan.CheckoutOrderPlan;
import com.memecommerce.order.app.plan.CheckoutOrderPlan.StockAction;
import com.memecommerce.order.port.service.OrderOutboxCompensateServiceV1;
import com.memecommerce.order.port.usecase.event.OrderOutboxPrepareCompensateRequest;
import com.memecommerce.order.port.usecase.general.request.CheckoutOrderRequest;
import com.memecommerce.reservation.port.export.InventoryReservationCommandOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderCompensateApplicationServiceImplV1 {
  private final InventoryReservationCommandOutboundPortV1 inventoryReservationCommandOutboundPort;
  private final InventoryCommandOutboundPortV1 inventoryCommandOutboundPort;
  private final OrderOutboxCompensateServiceV1 orderOutboxCompensateService;

  public void compensateCheckoutFailure(
      CheckoutOrderPlan plan,
      CheckoutOrderRequest request,
      String productId,
      boolean holdDone,
      boolean inventoryApplied,
      long appliedDelta) {

    boolean invRollbackFailed = false;
    boolean holdRollbackFailed = false;

    if (inventoryApplied) {
      try {
        rollbackInventoryDelta(productId, plan.getStockAction(), appliedDelta);
      } catch (Exception ignore) {
        invRollbackFailed = true;
      }
    }

    if (holdDone && plan.getReservationCommand() != null) {
      try {
        inventoryReservationCommandOutboundPort.release(plan.getReservationCommand());
      } catch (Exception ignore) {
        holdRollbackFailed = true;
      }
    }

    if (invRollbackFailed || holdRollbackFailed) {
      String orderId = plan.getOrderCommand().getCurrentOrderId();

      orderOutboxCompensateService.request(
          OrderOutboxPrepareCompensateRequest.of(
              orderId,
              plan.getOrderCommand().getIdempotencyKey(),
              productId,
              request.getOrderedSub(),
              plan.getReservationCommand().getReserveQty(),
              plan.getPrepareMode(),
              appliedDelta,
              holdDone,
              inventoryApplied,
              invRollbackFailed,
              holdRollbackFailed));
    }
  }

  private void rollbackInventoryDelta(String productId, StockAction stockAction, long delta) {
    if (delta == 0L) {
      return;
    }

    if (stockAction == StockAction.INCREASE_RESERVED) {
      inventoryCommandOutboundPort.release(productId, delta);
      return;
    }

    if (stockAction == StockAction.DECREASE_RESERVED) {
      inventoryCommandOutboundPort.reserved(productId, delta);
    }
  }
}

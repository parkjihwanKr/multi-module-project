package com.memecommerce.order.app.compensate;

import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.usecase.command.ReserveInventoryCommand;
import com.memecommerce.order.app.plan.PrepareOrderPlan;
import com.memecommerce.order.app.plan.PrepareOrderPlan.InventoryAction;
import com.memecommerce.order.port.service.OrderOutboxCompensateServiceV1;
import com.memecommerce.order.port.usecase.event.OrderOutboxPrepareCompensateRequest;
import com.memecommerce.order.port.usecase.general.request.PrepareOrderRequest;
import com.memecommerce.reservation.port.export.InventoryReservationCommandOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderCompensateApplicationServiceImplV1 {
  private final InventoryReservationCommandOutboundPortV1 inventoryReservationCommandOutboundPort;
  private final InventoryCommandOutboundPortV1 inventoryCommandOutboundPort;
  private final OrderOutboxCompensateServiceV1 orderOutboxCompensateService;

  public void compensatePrepareFailure(
      PrepareOrderPlan plan,
      PrepareOrderRequest request,
      String productId,
      boolean holdDone,
      boolean inventoryApplied,
      long appliedDelta) {

    boolean invRollbackFailed = false;
    boolean holdRollbackFailed = false;

    if (inventoryApplied) {
      try {
        rollbackInventoryDelta(productId, plan.getInventoryAction(), appliedDelta);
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
              plan.getInventoryAction().name(),
              appliedDelta,
              holdDone,
              inventoryApplied,
              invRollbackFailed,
              holdRollbackFailed));
    }
  }

  private void rollbackInventoryDelta(String productId, InventoryAction inventoryAction, long delta) {
    if (delta == 0L) {
      return;
    }

    if (inventoryAction == InventoryAction.INCREASE_RESERVED) {
      inventoryCommandOutboundPort.release(productId, delta);
      return;
    }

    if (inventoryAction == InventoryAction.DECREASE_RESERVED) {
      inventoryCommandOutboundPort.reserved(ReserveInventoryCommand.of(productId, delta));
    }
  }
}

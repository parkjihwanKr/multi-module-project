package com.memecommerce.order.app.compensate;

import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.usecase.command.ReserveInventoryCommand;
import com.memecommerce.order.app.plan.PrepareOrderPlan;
import com.memecommerce.order.app.plan.PrepareOrderPlan.InventoryAction;
import com.memecommerce.order.port.app.OrderCompensateApplicationServiceV1;
import com.memecommerce.order.port.service.OrderOutboxCompensateServiceV1;
import com.memecommerce.order.port.usecase.command.CompensatePrepareFailureCommand;
import com.memecommerce.order.port.usecase.command.ConfirmPaymentFailureCompensationCommand;
import com.memecommerce.order.port.usecase.event.OrderOutboxConfirmPaymentFailureRequest;
import com.memecommerce.order.port.usecase.event.OrderOutboxPrepareCompensateRequest;
import com.memecommerce.order.port.usecase.general.request.PrepareOrderRequest;
import com.memecommerce.order.port.usecase.txn.command.PrepareTxnCommand.PrepareMode;
import com.memecommerce.reservation.port.export.InventoryReservationCommandOutboundPortV1;
import com.memecommerce.reservation.port.usecase.command.HoldInventoryReservationCommand;
import java.time.Duration;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderCompensateApplicationServiceImplV1 implements OrderCompensateApplicationServiceV1 {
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
    compensatePrepareFailure(
        CompensatePrepareFailureCommand.builder()
            .orderId(plan.getOrderCommand().getCurrentOrderId())
            .idempotencyKey(plan.getOrderCommand().getIdempotencyKey())
            .productId(productId)
            .orderedSub(request.getOrderedSub())
            .reservedQty(plan.getReservationCommand() == null
                ? request.getQuantity()
                : plan.getReservationCommand().getReserveQty())
            .prepareMode(plan.getPrepareMode().name())
            .inventoryAction(plan.getInventoryAction().name())
            .appliedDelta(appliedDelta)
            .holdDone(holdDone)
            .inventoryApplied(inventoryApplied)
            .build());
  }

  @Override
  public void compensatePrepareFailure(CompensatePrepareFailureCommand command) {

    boolean invRollbackFailed = false;
    boolean holdRollbackFailed = false;

    if (command.isInventoryApplied()) {
      try {
        rollbackInventoryDelta(
            command.getProductId(),
            InventoryAction.valueOf(command.getInventoryAction()),
            command.getAppliedDelta());
      } catch (Exception ignore) {
        invRollbackFailed = true;
      }
    }

    if (command.isHoldDone()) {
      try {
        inventoryReservationCommandOutboundPort.release(
            HoldInventoryReservationCommand.of(
                command.getOrderId(),
                command.getOrderId(),
                command.getProductId(),
                command.getReservedQty(),
                Duration.ofMinutes(10),
                command.getOrderedSub(),
                command.getIdempotencyKey()));
      } catch (Exception ignore) {
        holdRollbackFailed = true;
      }
    }

    if (invRollbackFailed || holdRollbackFailed) {
      orderOutboxCompensateService.request(
          OrderOutboxPrepareCompensateRequest.of(
              command.getOrderId(),
              command.getIdempotencyKey(),
              command.getProductId(),
              command.getOrderedSub(),
              command.getReservedQty(),
              PrepareMode.valueOf(command.getPrepareMode()),
              command.getInventoryAction(),
              command.getAppliedDelta(),
              command.isHoldDone(),
              command.isInventoryApplied(),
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

  @Override
  public void confirmFailure(ConfirmPaymentFailureCompensationCommand command) {
    orderOutboxCompensateService.requestConfirmPaymentFailure(
        OrderOutboxConfirmPaymentFailureRequest.of(
            command.getOrderId(),
            command.getIdempotencyKey(),
            command.getProductId(),
            command.getOrderedSub(),
            command.getFailureReason()));
  }
}

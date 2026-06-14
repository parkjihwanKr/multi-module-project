package com.memecommerce.order.app.compensate;

import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.usecase.command.ReserveInventoryCommand;
import com.memecommerce.order.app.plan.PrepareOrderPlan;
import com.memecommerce.order.app.plan.PrepareOrderPlan.InventoryAction;
import com.memecommerce.order.port.app.OrderCompensateApplicationServiceV1;
import com.memecommerce.order.port.service.OrderOutboxCompensateServiceV1;
import com.memecommerce.order.port.usecase.checkout.CheckoutOrderItem;
import com.memecommerce.order.port.usecase.checkout.CheckoutReservationIds;
import com.memecommerce.order.port.usecase.command.CompensateCartCheckoutFailureCommand;
import com.memecommerce.order.port.usecase.command.CompensatePrepareFailureCommand;
import com.memecommerce.order.port.usecase.command.ConfirmPaymentFailureCompensationCommand;
import com.memecommerce.order.port.usecase.event.OrderOutboxConfirmPaymentFailureRequest;
import com.memecommerce.order.port.usecase.event.OrderOutboxPrepareCompensateRequest;
import com.memecommerce.order.port.usecase.request.PrepareOrderRequest;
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
  private static final Duration CART_CHECKOUT_HOLD_TTL = Duration.ofMinutes(15);

  public void compensatePrepareFailure(
      PrepareOrderPlan plan,
      PrepareOrderRequest request,
      String targetId,
      boolean holdDone,
      boolean inventoryApplied,
      long appliedDelta) {
    compensatePrepareFailure(
        CompensatePrepareFailureCommand.builder()
            .orderId(plan.getOrderCommand().getCurrentOrderId())
            .idempotencyKey(plan.getOrderCommand().getIdempotencyKey())
            .targetId(targetId)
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
  public void compensateCartCheckoutFailure(CompensateCartCheckoutFailureCommand command) {
    for (CheckoutOrderItem item : command.getCheckoutItems()) {
      boolean holdRollbackFailed = false;
      boolean invRollbackFailed = false;
      String reservationId =
          CheckoutReservationIds.orderProduct(item.getProductId(), command.getOrderId());

      try {
        inventoryReservationCommandOutboundPort.release(
            HoldInventoryReservationCommand.of(
                reservationId,
                reservationId,
                item.getProductId(),
                item.getQuantity(),
                CART_CHECKOUT_HOLD_TTL,
                command.getOrderedSub(),
                command.getIdempotencyKey()));
      } catch (Exception rollbackFailure) {
        holdRollbackFailed = true;
      }

      try {
        inventoryCommandOutboundPort.release(item.getProductId(), item.getQuantity());
      } catch (Exception rollbackFailure) {
        invRollbackFailed = true;
      }

      if (holdRollbackFailed || invRollbackFailed) {
        orderOutboxCompensateService.request(
            OrderOutboxPrepareCompensateRequest.of(
                reservationId,
                command.getIdempotencyKey(),
                item.getProductId(),
                command.getOrderedSub(),
                item.getQuantity(),
                PrepareMode.NEW,
                InventoryAction.INCREASE_RESERVED.name(),
                item.getQuantity(),
                true,
                true,
                invRollbackFailed,
                holdRollbackFailed));
      }
    }
  }

  @Override
  public void compensatePrepareFailure(CompensatePrepareFailureCommand command) {

    boolean invRollbackFailed = false;
    boolean holdRollbackFailed = false;

    if (command.isInventoryApplied()) {
      try {
        rollbackInventoryDelta(
            command.getTargetId(),
            InventoryAction.valueOf(command.getInventoryAction()),
            command.getAppliedDelta());
      } catch (Exception rollbackFailure) {
        invRollbackFailed = true;
      }
    }

    if (command.isHoldDone()) {
      try {
        inventoryReservationCommandOutboundPort.release(
            HoldInventoryReservationCommand.of(
                command.getOrderId(),
                command.getOrderId(),
                command.getTargetId(),
                command.getReservedQty(),
                Duration.ofMinutes(10),
                command.getOrderedSub(),
                command.getIdempotencyKey()));
      } catch (Exception rollbackFailure) {
        holdRollbackFailed = true;
      }
    }

    if (invRollbackFailed || holdRollbackFailed) {
      orderOutboxCompensateService.request(
          OrderOutboxPrepareCompensateRequest.of(
              command.getOrderId(),
              command.getIdempotencyKey(),
              command.getTargetId(),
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
            command.getTargetId(),
            command.getOrderedSub(),
            command.getFailureReason()));
  }
}

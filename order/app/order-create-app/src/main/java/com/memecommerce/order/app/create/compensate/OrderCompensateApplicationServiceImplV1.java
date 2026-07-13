package com.memecommerce.order.app.create.compensate;

import com.memecommerce.inventory.port.event.export.command.CompensatePrepareInventoryEventCommand;
import com.memecommerce.inventory.port.event.export.service.InventoryOutboxOutboundPortV1;
import com.memecommerce.order.app.create.CompensateCartCheckoutFailureCommand;
import com.memecommerce.order.contract.app.OrderCompensateApplicationServiceV1;
import com.memecommerce.order.port.create.compensate.command.CreateOrderOutboxPrepareCompensateCommand;
import com.memecommerce.order.port.create.compensate.service.CreateOrderOutboxCompensateServiceV1;
import com.memecommerce.order.port.create.usecase.command.CheckOutOrderItemCommand;
import com.memecommerce.reservation.port.export.event.command.ReleaseInventoryReservationEventCommand;
import com.memecommerce.reservation.port.export.event.service.InventoryReservationEventOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderCompensateApplicationServiceImplV1
    implements OrderCompensateApplicationServiceV1 {
  private static final String TARGET_TYPE_PRODUCT = "PRODUCT";
  private static final String PREPARE_MODE_NEW = "NEW";
  private static final String INVENTORY_ACTION_INCREASE_RESERVED = "INCREASE_RESERVED";

  private final InventoryReservationEventOutboundPortV1 reservationEventOutboundPort;
  private final InventoryOutboxOutboundPortV1 inventoryEventOutboundPort;
  private final CreateOrderOutboxCompensateServiceV1 orderOutboxCompensateService;

  @Override
  public void compensateCartCheckoutFailure(Object rawCommand) {
    CompensateCartCheckoutFailureCommand command = (CompensateCartCheckoutFailureCommand) rawCommand;
    for (CheckOutOrderItemCommand item : command.getCheckoutItems()) {
      if (!TARGET_TYPE_PRODUCT.equals(item.getTargetType())) {
        continue;
      }

      boolean holdRollbackFailed = false;
      boolean invRollbackFailed = false;
      String targetId = item.getTargetId();

      try {
        reservationEventOutboundPort.release(
            ReleaseInventoryReservationEventCommand.of(
                command.getOrderId(),
                targetId,
                command.getOrderedSub(),
                command.getIdempotencyKey(),
                item.getQuantity()));
      } catch (Exception rollbackFailure) {
        holdRollbackFailed = true;
      }

      try {
        inventoryEventOutboundPort.compensatePrepare(
            CompensatePrepareInventoryEventCommand.of(
                command.getOrderId(),
                targetId,
                command.getOrderedSub(),
                command.getIdempotencyKey(),
                item.getQuantity(),
                INVENTORY_ACTION_INCREASE_RESERVED,
                item.getQuantity(),
                false,
                holdRollbackFailed));
      } catch (Exception rollbackFailure) {
        invRollbackFailed = true;
      }

      if (holdRollbackFailed || invRollbackFailed) {
        orderOutboxCompensateService.request(
            CreateOrderOutboxPrepareCompensateCommand.of(
                command.getOrderId(),
                command.getIdempotencyKey(),
                targetId,
                command.getOrderedSub(),
                item.getQuantity(),
                PREPARE_MODE_NEW,
                INVENTORY_ACTION_INCREASE_RESERVED,
                item.getQuantity(),
                true,
                true,
                invRollbackFailed,
                holdRollbackFailed));
      }
    }
  }
}

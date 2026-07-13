package com.memecommerce.order.app.prepare;

import com.memecommerce.inventory.port.event.export.command.PrepareInventoryEventCommand;
import com.memecommerce.inventory.port.event.export.service.InventoryOutboxOutboundPortV1;
import com.memecommerce.order.app.prepare.command.HoldInventoryReservationCommand;
import com.memecommerce.order.app.prepare.plan.PrepareOrderPlan;
import com.memecommerce.order.app.prepare.plan.PrepareOrderPlan.InventoryAction;
import com.memecommerce.order.app.prepare.policy.PrepareOrderPolicyImplV1;
import com.memecommerce.order.contract.app.PrepareOrderApplicationServiceV1;
import com.memecommerce.order.contract.usecase.request.PrepareOrderRequest;
import com.memecommerce.order.contract.usecase.response.PrepareOrderResponse;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.port.service.prepare.PrepareOrderServiceV1;
import com.memecommerce.reservation.port.export.event.command.HoldInventoryReservationEventCommand;
import com.memecommerce.reservation.port.export.event.command.ReleaseInventoryReservationEventCommand;
import com.memecommerce.reservation.port.export.event.service.InventoryReservationEventOutboundPortV1;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserSnapshot;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PrepareOrderApplicationServiceImplV1 implements PrepareOrderApplicationServiceV1 {
  private final PrepareOrderPolicyImplV1 policy;
  private final PrepareOrderServiceV1 service;
  private final UserQueryOutboundPortV1 userOutboundPort;
  private final InventoryOutboxOutboundPortV1 inventoryEventOutboundPort;
  private final InventoryReservationEventOutboundPortV1 inventoryReservationEventOutboundPort;

  @Override
  public PrepareOrderResponse prepare(PrepareOrderRequest request) {
    UserSnapshot userSnapshot = resolveUserSnapshot(request);
    ItemTargetSnapshot itemTargetSnapshot =
        ItemTargetSnapshot.requestSnapshot(
            request.getTargetId(), request.getTargetType(), request.getTotalPrice());

    Optional<Order> existingOrderOpt =
        service.findPendingOrderByTargetIdAndOrderedSub(
            request.getTargetId(), request.getOrderedSub());

    PrepareOrderPlan plan = policy.plan(
        request, itemTargetSnapshot, existingOrderOpt, userSnapshot);

    Order order = service.prepare(plan.getOrderCommand());
    publishProductPrepareEvents(plan, order, existingOrderOpt);

    return PrepareOrderResponse.of(
        order.getId(),
        order.getOrderType() == null ? null : order.getOrderType().getCode(),
        order.getIdempotencyKey(),
        order.getTargetId(),
        order.getQuantity(),
        order.getTotalPrice(),
        order.getStatus() == null ? null : order.getStatus().getCode(),
        plan.getPrepareMode() == null ? null : plan.getPrepareMode().name(),
        plan.isDuplicated(),
        null);
  }

  private UserSnapshot resolveUserSnapshot(PrepareOrderRequest request) {
    if (Boolean.TRUE.equals(request.getUseProfileShippingInfo())) {
      return userOutboundPort.getUserSnapshot(request.getOrderedSub());
    }

    userOutboundPort.validateUserOrThrow(request.getOrderedSub());
    return null;
  }

  private void publishProductPrepareEvents(
      PrepareOrderPlan plan, Order order, Optional<Order> existingOrderOpt) {
    if (order.getOrderType() != OrderType.PRODUCT) {
      return;
    }

    HoldInventoryReservationCommand reservationCommand = plan.getReservationCommand();
    if (reservationCommand != null && plan.getPrepareMode().name().equals("OVERWRITE")) {
      existingOrderOpt.ifPresent(
          existingOrder ->
              inventoryReservationEventOutboundPort.release(
                  ReleaseInventoryReservationEventCommand.of(
                      existingOrder.getId(),
                      existingOrder.getTargetId(),
                      existingOrder.getOrderedSub(),
                      existingOrder.getIdempotencyKey(),
                      existingOrder.getQuantity())));
    }

    if (reservationCommand != null && !plan.getPrepareMode().name().equals("REUSE")) {
      inventoryReservationEventOutboundPort.hold(
          HoldInventoryReservationEventCommand.of(
              reservationCommand.getCurrentOrderId(),
              reservationCommand.getProductId(),
              reservationCommand.getReserveQty(),
              reservationCommand.getTtl(),
              reservationCommand.getOrderedSub(),
              reservationCommand.getIdempotencyKey()));
    }

    if (plan.getInventoryAction() != InventoryAction.NONE && plan.getInventoryDelta() > 0L) {
      inventoryEventOutboundPort.prepare(
          PrepareInventoryEventCommand.of(
              order.getId(),
              order.getTargetId(),
              order.getOrderedSub(),
              order.getIdempotencyKey(),
              order.getQuantity(),
              plan.getInventoryAction().name(),
              plan.getInventoryDelta()));
    }
  }
}

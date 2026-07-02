package com.memecommerce.order.app;

import com.memecommerce.inventory.port.event.export.command.PrepareInventoryEventCommand;
import com.memecommerce.inventory.port.event.export.service.InventoryEventOutboundPortV1;
import com.memecommerce.order.app.plan.PrepareOrderPlan;
import com.memecommerce.order.app.plan.PrepareOrderPlan.InventoryAction;
import com.memecommerce.order.app.policy.OrderPolicies;
import com.memecommerce.order.app.support.ItemTargetSnapshot;
import com.memecommerce.order.contract.app.PrepareOrderApplicationServiceV1;
import com.memecommerce.order.contract.usecase.request.PrepareOrderRequest;
import com.memecommerce.order.contract.usecase.response.PrepareOrderResponse;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.port.service.OrderCommandServiceV1;
import com.memecommerce.order.port.service.OrderQueryServiceV1;
import com.memecommerce.reservation.port.export.event.command.HoldInventoryReservationEventCommand;
import com.memecommerce.reservation.port.export.event.command.ReleaseInventoryReservationEventCommand;
import com.memecommerce.reservation.port.export.event.service.InventoryReservationEventOutboundPortV1;
import com.memecommerce.reservation.port.usecase.command.HoldInventoryReservationCommand;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserSnapshot;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PrepareOrderApplicationServiceImplV1 implements PrepareOrderApplicationServiceV1 {
  private final OrderPolicies policies;
  private final OrderQueryServiceV1 orderQueryService;
  private final OrderCommandServiceV1 orderCommandService;
  private final UserQueryOutboundPortV1 userOutboundPort;
  private final InventoryEventOutboundPortV1 inventoryEventOutboundPort;
  private final InventoryReservationEventOutboundPortV1 inventoryReservationEventOutboundPort;

  @Override
  public PrepareOrderResponse prepare(PrepareOrderRequest request) {
    UserSnapshot userSnapshot = resolveUserSnapshot(request);
    ItemTargetSnapshot itemTargetSnapshot =
        ItemTargetSnapshot.requestSnapshot(
            request.getTargetId(), request.getTargetType(), request.getTotalPrice());

    Optional<Order> existingOrderOpt =
        orderQueryService.findPendingOrderByTargetIdAndOrderedSub(
            request.getTargetId(), request.getOrderedSub());

    PrepareOrderPlan plan =
        policies.planPrepare(request, itemTargetSnapshot, existingOrderOpt, userSnapshot);

    Order order = orderCommandService.prepare(plan.getOrderCommand());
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

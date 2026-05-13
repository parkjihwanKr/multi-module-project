package com.memecommerce.order.app;

import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.export.InventoryQueryOutboundPortV1;
import com.memecommerce.inventory.port.usecase.snapshot.InventorySnapshot;
import com.memecommerce.order.app.plan.CancelOrderPlan;
import com.memecommerce.order.app.policy.cancel.CancelOrderPolicyV1;
import com.memecommerce.order.domain.OrderAssert;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.port.app.OrderCancelApplicationServiceV1;
import com.memecommerce.order.port.service.OrderCommandServiceV1;
import com.memecommerce.order.port.service.OrderQueryServiceV1;
import com.memecommerce.order.port.usecase.general.request.CancelOrderRequest;
import com.memecommerce.order.port.usecase.general.response.CancelOrderResponse;
import com.memecommerce.reservation.port.export.InventoryReservationCommandOutboundPortV1;
import com.memecommerce.reservation.port.usecase.command.HoldInventoryReservationCommand;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import java.time.Duration;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderCancelApplicationServiceImplV1 implements OrderCancelApplicationServiceV1 {
  private final UserQueryOutboundPortV1 userOutboundPort;
  private final OrderQueryServiceV1 orderQueryService;
  private final CancelOrderPolicyV1 cancelOrderPolicy;
  private final OrderCommandServiceV1 orderCommandService;
  private final InventoryReservationCommandOutboundPortV1 inventoryReservationCommandOutboundPort;
  private final InventoryCommandOutboundPortV1 inventoryCommandOutboundPort;
  private final InventoryQueryOutboundPortV1 inventoryQueryOutboundPort;

  @Override
  public CancelOrderResponse cancel(CancelOrderRequest request) {
    userOutboundPort.validateUserOrThrow(request.getOrderedSub());

    Order order = orderQueryService.getPrepareOrderByIdAndOrderedSub(request.getId(), request.getOrderedSub());
    if (order.getStatus().equals(OrderStatus.CANCELLED)) {
      OrderAssert.assertMatchedIdempotencyKey(order.getIdempotencyKey(), request.getIdempotencyKey());
      completeCancellationResources(order);
      return CancelOrderResponse.from(order);
    }

    CancelOrderPlan plan = cancelOrderPolicy.plan(request, order);
    Order cancelled = orderCommandService.cancel(plan.getTxnCommand());
    completeCancellationResources(cancelled);
    return CancelOrderResponse.from(cancelled);
  }

  private void completeCancellationResources(Order cancelled) {
    releaseReservationIfNeeded(cancelled);
    releaseInventoryIfNeeded(cancelled);
  }

  private void releaseReservationIfNeeded(Order cancelled) {
    inventoryReservationCommandOutboundPort.release(
        HoldInventoryReservationCommand.of(
            null,
            cancelled.getId(),
            cancelled.getProductId(),
            cancelled.getQuantity(),
            Duration.ofMinutes(10),
            cancelled.getOrderedSub(),
            cancelled.getIdempotencyKey()));
  }

  private void releaseInventoryIfNeeded(Order cancelled) {
    InventorySnapshot inventory = inventoryQueryOutboundPort.getById(cancelled.getProductId());
    long reservedQty = inventory.getReservedQty() == null ? 0L : inventory.getReservedQty();
    if (reservedQty < cancelled.getQuantity()) {
      return;
    }
    inventoryCommandOutboundPort.release(cancelled.getProductId(), cancelled.getQuantity());
  }
}

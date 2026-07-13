package com.memecommerce.order.app.cancel;

import com.memecommerce.inventory.port.event.export.command.CompensatePrepareInventoryEventCommand;
import com.memecommerce.inventory.port.event.export.service.InventoryOutboxOutboundPortV1;
import com.memecommerce.order.app.cancel.plan.CancelOrderPlan;
import com.memecommerce.order.app.cancel.policy.CancelOrderPolicyImplV1;
import com.memecommerce.order.contract.app.CancelUnpaidOrderApplicationServiceV1;
import com.memecommerce.order.contract.usecase.request.CancelOrderRequest;
import com.memecommerce.order.contract.usecase.response.CancelOrderResponse;
import com.memecommerce.order.domain.OrderAssert;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.cancel.service.CancelOrderServiceV1;
import com.memecommerce.order.port.query.service.OrderQueryServiceV1;
import com.memecommerce.reservation.port.export.event.command.ReleaseInventoryReservationEventCommand;
import com.memecommerce.reservation.port.export.event.service.InventoryReservationEventOutboundPortV1;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CancelUnpaidOrderApplicationServiceImplV1
    implements CancelUnpaidOrderApplicationServiceV1 {
  private final UserQueryOutboundPortV1 userOutboundPort;
  private final OrderQueryServiceV1 orderQueryService;
  private final CancelOrderPolicyImplV1 policy;
  private final CancelOrderServiceV1 cancelOrderService;
  private final InventoryOutboxOutboundPortV1 inventoryEventOutboundPort;
  private final InventoryReservationEventOutboundPortV1 inventoryReservationEventOutboundPort;

  @Override
  public CancelOrderResponse cancel(CancelOrderRequest request) {
    // 1) 사용자 검증 및 주문 조회
    userOutboundPort.validateUserOrThrow(request.getOrderedSub());
    Order order = orderQueryService.getById(request.getId());
    if (!order.getOrderedSub().equals(request.getOrderedSub())) {
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDERED_SUB);
    }

    // 2) 이미 취소된 주문은 멱등 성공으로 반환
    if (order.getStatus().equals(OrderStatus.CANCELLED)) {
      OrderAssert.assertMatchedIdempotencyKey(
          order.getIdempotencyKey(), request.getIdempotencyKey());
      return CancelOrderResponse.of(
          order.getId(),
          request.getTargetType(),
          request.getTargetId(),
          order.getQuantity(),
          order.getItemOwnerSub(),
          order.getOrderedSub(),
          order.getIdempotencyKey(),
          order.getStatus().getCode());
    }

    // 3) 주문 취소 후 상품 재고/예약 해제를 outbox로 위임
    CancelOrderPlan plan = policy.plan(request, order);
    Order cancelled = cancelOrderService.cancel(plan.getTxnCommand());
    publishProductInventoryReleaseOutbox(cancelled, request.getIdempotencyKey());

    return CancelOrderResponse.of(
        cancelled.getId(),
        request.getTargetType(),
        request.getTargetId(),
        cancelled.getQuantity(),
        cancelled.getItemOwnerSub(),
        cancelled.getOrderedSub(),
        cancelled.getIdempotencyKey(),
        cancelled.getStatus().getCode());
  }

  private void publishProductInventoryReleaseOutbox(Order order, String idempotencyKey) {
    if (order.getOrderType() != OrderType.PRODUCT) {
      return;
    }

    inventoryEventOutboundPort.compensatePrepare(
        CompensatePrepareInventoryEventCommand.of(
            order.getId(),
            order.getTargetId(),
            order.getOrderedSub(),
            idempotencyKey,
            order.getQuantity(),
            "INCREASE_RESERVED",
            order.getQuantity(),
            false,
            false));
    inventoryReservationEventOutboundPort.release(
        ReleaseInventoryReservationEventCommand.of(
            order.getId(),
            order.getTargetId(),
            order.getOrderedSub(),
            idempotencyKey,
            order.getQuantity()));
  }
}

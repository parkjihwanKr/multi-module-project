package com.memecommerce.order.app.support;

import com.memecommerce.inventory.port.event.export.command.ConfirmPaymentInventoryEventCommand;
import com.memecommerce.inventory.port.event.export.service.InventoryEventOutboundPortV1;
import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.export.InventoryQueryOutboundPortV1;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.port.service.OrderCommandServiceV1;
import com.memecommerce.order.port.service.OrderQueryServiceV1;
import com.memecommerce.product.port.export.service.ProductCommandOutboundPortV1;
import com.memecommerce.reservation.port.export.InventoryReservationCommandOutboundPortV1;
import com.memecommerce.reservation.port.export.InventoryReservationQueryOutboundPortV1;
import com.memecommerce.reservation.port.export.event.command.ConfirmInventoryReservationEventCommand;
import com.memecommerce.reservation.port.export.event.service.InventoryReservationEventOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderConfirmedPaymentCompletionService {

  private final OrderQueryServiceV1 orderQueryService;
  private final OrderCommandServiceV1 orderCommandService;
  private final InventoryReservationQueryOutboundPortV1 inventoryReservationQueryOutboundPort;
  private final InventoryReservationCommandOutboundPortV1 inventoryReservationCommandOutboundPort;
  private final InventoryQueryOutboundPortV1 inventoryQueryOutboundPort;
  private final InventoryCommandOutboundPortV1 inventoryCommandOutboundPort;
  private final ProductCommandOutboundPortV1 productCommandOutboundPort;
  private final InventoryEventOutboundPortV1 inventoryEventOutboundPort;
  private final InventoryReservationEventOutboundPortV1 inventoryReservationEventOutboundPort;

  public void complete(String orderId) {
    Order order = orderQueryService.getById(orderId);
    completePayment(order.getId());
  }

  public Order completePayment(String orderId) {
    // 1) 결제 확정 대상 주문 조회
    Order order = orderQueryService.getById(orderId);

    // 2) 이미 PAID면 멱등 성공
    if (order.getStatus() == OrderStatus.PAID) {
      return order;
    }

    if (order.getOrderType() != OrderType.PRODUCT) {
      return orderCommandService.markPaidIfAwaitingPayment(order.getId());
    }

    // 3) 상품 주문의 재고 차감과 예약 consume은 각 도메인 outbox consumer가 처리
    inventoryEventOutboundPort.confirmPayment(
        ConfirmPaymentInventoryEventCommand.of(
            order.getId(),
            order.getTargetId(),
            order.getOrderedSub(),
            order.getIdempotencyKey(),
            order.getQuantity()));
    inventoryReservationEventOutboundPort.confirm(
        ConfirmInventoryReservationEventCommand.of(
            order.getId(), order.getIdempotencyKey(), order.getQuantity()));

    // 4) outbox 생성 후 주문은 PAID로 전환
    return orderCommandService.markPaidIfAwaitingPayment(order.getId());
  }
}

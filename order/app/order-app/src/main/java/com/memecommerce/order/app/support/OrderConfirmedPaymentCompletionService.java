package com.memecommerce.order.app.support;

import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.export.InventoryQueryOutboundPortV1;
import com.memecommerce.inventory.port.usecase.snapshot.InventorySnapshot;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.port.service.OrderCommandServiceV1;
import com.memecommerce.order.port.service.OrderQueryServiceV1;
import com.memecommerce.product.port.export.service.ProductCommandOutboundPortV1;
import com.memecommerce.reservation.port.export.InventoryReservationCommandOutboundPortV1;
import com.memecommerce.reservation.port.export.InventoryReservationQueryOutboundPortV1;
import com.memecommerce.reservation.port.usecase.command.HoldInventoryReservationCommand;
import com.memecommerce.reservation.port.usecase.query.GetInventoryReservationQuery;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;
import java.time.Duration;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderConfirmedPaymentCompletionService {

  private static final Duration HOLD_TTL = Duration.ofMinutes(15);
  private static final String RESERVATION_STATUS_HELD = "HELD";
  private static final String RESERVATION_STATUS_RELEASED = "RELEASED";
  private static final String RESERVATION_STATUS_CONSUMED = "CONSUMED";

  private final OrderQueryServiceV1 orderQueryService;
  private final OrderCommandServiceV1 orderCommandService;
  private final InventoryReservationQueryOutboundPortV1 inventoryReservationQueryOutboundPort;
  private final InventoryReservationCommandOutboundPortV1 inventoryReservationCommandOutboundPort;
  private final InventoryQueryOutboundPortV1 inventoryQueryOutboundPort;
  private final InventoryCommandOutboundPortV1 inventoryCommandOutboundPort;
  private final ProductCommandOutboundPortV1 productCommandOutboundPort;

  public void complete(String orderId){
    // 1) Outbox에서는 order의 조회가 필요하기 때문에 complete 함수로 사용
    Order order = orderQueryService.getById(orderId);

    // 2) 이후의 프로세스는 ConfirmPaymentApplicationServiceImplV1와 동일
    completePayment(order.getId());
  }

  public Order completePayment(String orderId) {
    // 1) 결제 확정 후속 처리 대상 주문을 조회한다.
    Order order = orderQueryService.getById(orderId);

    // 2) 이미 PAID 상태인 주문이면 멱등 성공으로 보고 현재 주문을 반환한다.
    // 변경 여부를 확인하는 것이기 때문에, 해당 검증은 타당함.
    if (order.getStatus() == OrderStatus.PAID) {
      return order;
    }

    if (order.getOrderType() != OrderType.PRODUCT) {
      return orderCommandService.markPaidIfAwaitingPayment(order.getId());
    }

    // 3) 주문에 연결된 재고 예약 스냅샷을 조회한다.
    InventoryReservationSnapshot reservationSnapshot =
        inventoryReservationQueryOutboundPort.get(
            GetInventoryReservationQuery.of(order.getId(), order.getQuantity()));

    // 4) 재고 예약 상태를 기준으로 후속 처리 방향을 결정한다.
    String reservationStatus = reservationSnapshot.getStatus();

    if (RESERVATION_STATUS_HELD.equals(reservationStatus)) {
      // 5) HELD 상태의 재고 예약을 RELEASED 상태로 변경한다.
      inventoryReservationCommandOutboundPort.release(
          HoldInventoryReservationCommand.of(
              order.getId(),
              order.getId(),
              order.getTargetId(),
              order.getQuantity(),
              HOLD_TTL,
              order.getOrderedSub(),
              order.getIdempotencyKey()));
    }

    // 6) 상품 재고 스냅샷을 조회한다.
    InventorySnapshot inventorySnapshot = inventoryQueryOutboundPort.getById(order.getTargetId());

    // 7) 예약 수량이 null인 경우 0으로 보정한다.
    long reservedQty =
        inventorySnapshot.getReservedQty() == null ? 0L : inventorySnapshot.getReservedQty();

    if (reservedQty >= order.getQuantity()) {
      // 8) 예약 수량이 주문 수량 이상이면 실제 재고를 차감하고 예약 수량을 소비 처리한다.
      inventorySnapshot =
          inventoryCommandOutboundPort.consume(order.getTargetId(), order.getQuantity());

    } else if (!isAlreadyReleasedOrConsumed(reservationStatus)) {
      // 9) 예약 수량이 부족하고 이미 release/consume 된 상태도 아니면 정합성 오류로 처리한다.
      throw new IllegalStateException(
          "inventory reserved quantity is insufficient for confirmed payment. orderId="
              + order.getId()
              + ", productId="
              + order.getTargetId()
              + ", reservedQty="
              + reservedQty
              + ", orderQty="
              + order.getQuantity()
              + ", reservationStatus="
              + reservationStatus);
    }

    // 10) 차감 이후 판매 가능 수량이 0이면 상품을 SOLD_OUT 상태로 변경한다.
    if (inventorySnapshot.getAvailableQty() == 0L) {
      productCommandOutboundPort.updateSoldOut(inventorySnapshot.getProductId());
    }

    // 11) 주문이 결제 대기 상태이면 PAID 상태로 변경하고 최종 주문을 반환한다.
    return orderCommandService.markPaidIfAwaitingPayment(order.getId());
  }

  private boolean isAlreadyReleasedOrConsumed(String reservationStatus) {
    // 1) 재고 예약이 이미 해제 또는 소비된 상태인지 확인한다.
    return RESERVATION_STATUS_RELEASED.equals(reservationStatus)
        || RESERVATION_STATUS_CONSUMED.equals(reservationStatus);
  }
}
package com.memecommerce.order.app.support;

import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.export.InventoryQueryOutboundPortV1;
import com.memecommerce.inventory.port.usecase.snapshot.InventorySnapshot;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.port.service.OrderCommandServiceV1;
import com.memecommerce.order.port.service.OrderQueryServiceV1;
import com.memecommerce.product.port.export.ProductCommandOutboundPortV1;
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
    // 1) Outbox?먯꽌??order??議고쉶媛 ?꾩슂?섍린 ?뚮Ц??complete ?⑥닔濡??ъ슜
    Order order = orderQueryService.getById(orderId);

    // 2) ?댄썑???꾨줈?몄뒪??ConfirmPaymentApplicationServiceImplV1? ?숈씪
    completePayment(order.getId());
  }

  public Order completePayment(String orderId) {
    // 1) 寃곗젣 ?뺤젙 ?꾩냽 泥섎━ ???二쇰Ц??議고쉶?쒕떎.
    Order order = orderQueryService.getById(orderId);

    // 2) ?대? PAID ?곹깭??二쇰Ц?대㈃ 硫깅벑 ?깃났?쇰줈 蹂닿퀬 ?꾩옱 二쇰Ц??諛섑솚?쒕떎.
    // 蹂寃??щ?瑜??뺤씤?섎뒗 寃껋씠湲??뚮Ц?? ?대떦 寃利앹? ??뱁븿.
    if (order.getStatus() == OrderStatus.PAID) {
      return order;
    }

    if (order.getOrderType() != OrderType.PRODUCT) {
      return orderCommandService.markPaidIfAwaitingPayment(order.getId());
    }

    // 3) 二쇰Ц???곌껐???ш퀬 ?덉빟 ?ㅻ깄?룹쓣 議고쉶?쒕떎.
    InventoryReservationSnapshot reservationSnapshot =
        inventoryReservationQueryOutboundPort.get(
            GetInventoryReservationQuery.of(order.getId(), order.getQuantity()));

    // 4) ?ш퀬 ?덉빟 ?곹깭瑜?湲곗??쇰줈 ?꾩냽 泥섎━ 諛⑺뼢??寃곗젙?쒕떎.
    String reservationStatus = reservationSnapshot.getStatus();

    if (RESERVATION_STATUS_HELD.equals(reservationStatus)) {
      // 5) HELD ?곹깭???ш퀬 ?덉빟??RELEASED ?곹깭濡?蹂寃쏀븳??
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

    // 6) ?곹뭹 ?ш퀬 ?ㅻ깄?룹쓣 議고쉶?쒕떎.
    InventorySnapshot inventorySnapshot = inventoryQueryOutboundPort.getById(order.getTargetId());

    // 7) ?덉빟 ?섎웾??null??寃쎌슦 0?쇰줈 蹂댁젙?쒕떎.
    long reservedQty =
        inventorySnapshot.getReservedQty() == null ? 0L : inventorySnapshot.getReservedQty();

    if (reservedQty >= order.getQuantity()) {
      // 8) ?덉빟 ?섎웾??二쇰Ц ?섎웾 ?댁긽?대㈃ ?ㅼ젣 ?ш퀬瑜?李④컧?섍퀬 ?덉빟 ?섎웾???뚮퉬 泥섎━?쒕떎.
      inventorySnapshot =
          inventoryCommandOutboundPort.consume(order.getTargetId(), order.getQuantity());

    } else if (!isAlreadyReleasedOrConsumed(reservationStatus)) {
      // 9) ?덉빟 ?섎웾??遺議깊븯怨??대? release/consume ???곹깭???꾨땲硫??뺥빀???ㅻ쪟濡?泥섎━?쒕떎.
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

    // 10) 李④컧 ?댄썑 ?먮ℓ 媛???섎웾??0?대㈃ ?곹뭹??SOLD_OUT ?곹깭濡?蹂寃쏀븳??
    if (inventorySnapshot.getAvailableQty() == 0L) {
      productCommandOutboundPort.updateSoldOut(inventorySnapshot.getProductId());
    }

    // 11) 二쇰Ц??寃곗젣 ?湲??곹깭?대㈃ PAID ?곹깭濡?蹂寃쏀븯怨?理쒖쥌 二쇰Ц??諛섑솚?쒕떎.
    return orderCommandService.markPaidIfAwaitingPayment(order.getId());
  }

  private boolean isAlreadyReleasedOrConsumed(String reservationStatus) {
    // 1) ?ш퀬 ?덉빟???대? ?댁젣 ?먮뒗 ?뚮퉬???곹깭?몄? ?뺤씤?쒕떎.
    return RESERVATION_STATUS_RELEASED.equals(reservationStatus)
        || RESERVATION_STATUS_CONSUMED.equals(reservationStatus);
  }
}
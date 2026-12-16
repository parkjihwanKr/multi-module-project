package com.memecommerce.order.app.prepare.command;

import java.time.Duration;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class HoldInventoryReservationCommand {

  private final String prevOrderId;
  private final String currentOrderId;
  private final String productId;
  private final Long reserveQty;
  private final Duration ttl;
  private final String orderedSub; // 선택(누가 예약했는지)
  private final String idempotencyKey; // 선택(prepare 요청 멱등키와 연결)

  @Builder
  private HoldInventoryReservationCommand(
      String prevOrderId,
      String currentOrderId,
      String productId,
      Long reserveQty,
      Duration ttl,
      String orderedSub,
      String idempotencyKey) {
    this.prevOrderId = prevOrderId;
    this.currentOrderId = currentOrderId;
    this.productId = productId;
    this.reserveQty = reserveQty;
    this.ttl = ttl;
    this.orderedSub = orderedSub;
    this.idempotencyKey = idempotencyKey;
  }

  public static HoldInventoryReservationCommand of(
      String prevOrderId,
      String currentOrderId,
      String productId,
      Long reserveQty,
      Duration ttl,
      String orderedSub,
      String idempotencyKey) {
    return HoldInventoryReservationCommand.builder()
        .prevOrderId(prevOrderId)
        .currentOrderId(currentOrderId)
        .productId(productId)
        .reserveQty(reserveQty)
        .ttl(ttl)
        .orderedSub(orderedSub)
        .idempotencyKey(idempotencyKey)
        .build();
  }
}

package com.memecommerce.order.contract.usecase.response;

import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PrepareOrderResponse {

  private final String orderId;
  private final String targetType;
  private final String idempotencyKey;
  private final String targetId;
  private final long quantity;
  private final String totalPrice;
  private final String status;
  private final String prepareMode;
  private final boolean duplicated;
  private final Long reservationExpiresAtEpochMillis;

  public static PrepareOrderResponse of(
      String orderId,
      String targetType,
      String idempotencyKey,
      String targetId,
      long quantity,
      BigDecimal totalPrice,
      String status,
      String prepareMode,
      boolean duplicated,
      Long expiresAt) {
    return PrepareOrderResponse.builder()
        .orderId(orderId)
        .targetType(targetType)
        .idempotencyKey(idempotencyKey)
        .targetId(targetId)
        .quantity(quantity)
        .totalPrice(totalPrice == null ? null : totalPrice.toPlainString())
        .status(status)
        .prepareMode(prepareMode)
        .duplicated(duplicated)
        .reservationExpiresAtEpochMillis(expiresAt)
        .build();
  }
}

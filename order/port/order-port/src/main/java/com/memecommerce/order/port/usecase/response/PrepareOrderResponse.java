package com.memecommerce.order.port.usecase.response;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.txn.command.PrepareTxnCommand.PrepareMode;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PrepareOrderResponse {

  private final String orderId;
  private final String orderType;
  private final String idempotencyKey;
  private final String productId;
  private final long quantity;
  private final java.math.BigDecimal totalPrice;
  private final String status;
  private final String prepareMode;
  private final boolean duplicated;
  private final Long reservationExpiresAtEpochMillis;

  public static PrepareOrderResponse from(
      Order order, PrepareMode mode, boolean duplicated, Long expiresAt) {
    return PrepareOrderResponse.builder()
        .orderId(order.getId())
        .orderType(order.getOrderType().getCode())
        .idempotencyKey(order.getIdempotencyKey())
        .productId(order.getProductId())
        .quantity(order.getQuantity())
        .totalPrice(order.getTotalPrice())
        .status(order.getStatus().name())
        .prepareMode(mode.name())
        .duplicated(duplicated)
        .reservationExpiresAtEpochMillis(expiresAt)
        .build();
  }
}

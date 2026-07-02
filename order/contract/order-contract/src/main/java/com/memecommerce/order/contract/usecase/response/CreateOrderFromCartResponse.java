package com.memecommerce.order.contract.usecase.response;

import java.math.BigDecimal;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public final class CreateOrderFromCartResponse {
  private final String orderId;
  private final String idempotencyKey;
  private final BigDecimal amount;
  private final String orderName;
  private final String status;
  private final Long reservationExpiresAtEpochMillis;
  private final List<Item> items;

  public static CreateOrderFromCartResponse of(
      String orderId,
      String idempotencyKey,
      BigDecimal amount,
      String orderName,
      String status,
      Long reservationExpiresAtEpochMillis,
      List<Item> items) {
    return CreateOrderFromCartResponse.builder()
        .orderId(orderId)
        .idempotencyKey(idempotencyKey)
        .amount(amount)
        .orderName(orderName)
        .status(status)
        .reservationExpiresAtEpochMillis(reservationExpiresAtEpochMillis)
        .items(List.copyOf(items))
        .build();
  }

  @Getter
  @Builder
  public static final class Item {
    private final String cartItemId;
    private final String targetType;
    private final String targetId;
    private final String itemName;
    private final long quantity;
    private final BigDecimal unitPrice;
    private final BigDecimal totalPrice;
  }
}

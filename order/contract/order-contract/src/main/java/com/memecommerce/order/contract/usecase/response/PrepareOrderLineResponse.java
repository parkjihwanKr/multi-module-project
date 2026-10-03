package com.memecommerce.order.contract.usecase.response;

import java.math.BigDecimal;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PrepareOrderLineResponse {

  private final String orderId;
  private final String idempotencyKey;
  private final String totalPrice;
  private final String status;
  private final List<Item> items;

  public static PrepareOrderLineResponse of(
      String orderId,
      String idempotencyKey,
      BigDecimal totalPrice,
      String status,
      List<Item> items) {
    return PrepareOrderLineResponse.builder()
        .orderId(orderId)
        .idempotencyKey(idempotencyKey)
        .totalPrice(totalPrice.toPlainString())
        .status(status)
        .items(items == null ? List.of() : List.copyOf(items))
        .build();
  }

  @Getter
  @Builder
  public static class Item {
    private final String targetType;
    private final String targetId;
    private final String targetItemColor;
    private final String targetItemSize;
    private final long quantity;
    private final String unitPrice;
    private final String totalPrice;
  }
}

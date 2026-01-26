package com.memecommerce.order.port.usecase.txn.command;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class DraftPrepareCommand {

  // 주문
  private final String prevOrderId;
  private final String currentOrderId;
  private final String idempotencyKey;
  private final String orderedSub;

  // 상품
  private final String productId;
  private final long quantity;
  private final long amount;

  // 수령인 정보
  private final String recipientName;
  private final String recipientAddress;
  private final String recipientPhoneNumber;
  private final String shippingMemo;

  public static DraftPrepareCommand of(
      String prevOrderId,
      String currentOrderId,
      String idempotencyKey,
      String orderedSub,
      String productId,
      long amount,
      long quantity,
      String recipientName,
      String recipientAddress,
      String recipientPhoneNumber,
      String shippingMemo
  ) {
    return DraftPrepareCommand.builder()
        .prevOrderId(prevOrderId)
        .currentOrderId(currentOrderId)
        .idempotencyKey(idempotencyKey)
        .orderedSub(orderedSub)
        .productId(productId)
        .amount(amount)
        .quantity(quantity)
        .recipientName(recipientName)
        .recipientAddress(recipientAddress)
        .recipientPhoneNumber(recipientPhoneNumber)
        .shippingMemo(shippingMemo)
        .build();
  }

  public boolean isOverwrite() {
    return prevOrderId != null
        && !prevOrderId.isBlank()
        && currentOrderId != null
        && !currentOrderId.isBlank()
        && !prevOrderId.equals(currentOrderId);
  }
}

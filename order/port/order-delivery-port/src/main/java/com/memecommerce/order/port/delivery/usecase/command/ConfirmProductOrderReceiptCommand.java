package com.memecommerce.order.port.delivery.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;

public record ConfirmProductOrderReceiptCommand(
    String orderId, String orderedSub, String idempotencyKey) {
  public ConfirmProductOrderReceiptCommand {
    orderId = ValidationAssert.requireNonBlank("orderId", orderId);
    orderedSub = ValidationAssert.requireNonBlank("orderedSub", orderedSub);
    idempotencyKey = ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
  }

  public static ConfirmProductOrderReceiptCommand of(
      String orderId, String orderedSub, String idempotencyKey) {
    return new ConfirmProductOrderReceiptCommand(orderId, orderedSub, idempotencyKey);
  }
}

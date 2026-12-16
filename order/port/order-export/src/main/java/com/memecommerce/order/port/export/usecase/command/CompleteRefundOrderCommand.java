package com.memecommerce.order.port.export.usecase.command;

import lombok.Getter;

@Getter
public final class CompleteRefundOrderCommand {
  private final String orderId;
  private final String idempotencyKey;

  private CompleteRefundOrderCommand(String orderId, String idempotencyKey) {
    this.orderId = requireNonBlank("orderId", orderId);
    this.idempotencyKey = requireNonBlank("idempotencyKey", idempotencyKey);
  }

  public static CompleteRefundOrderCommand of(String orderId, String idempotencyKey) {
    return new CompleteRefundOrderCommand(orderId, idempotencyKey);
  }

  private static String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
    return value;
  }
}

package com.memecommerce.payment.contract.event;

import com.memecommerce.common.contract.ValidationAssert;

public enum EventType {
  PAYMENT_CONFIRMED("PAYMENT_CONFIRMED"),
  PAYMENT_REFUND_REQUESTED("PAYMENT_REFUND_REQUESTED"),
  ORDER_REFUND_COMPLETED("ORDER_REFUND_COMPLETED"),
  PAYMENT_REFUNDED("PAYMENT_REFUNDED"),
  PAYMENT_CANCELED("PAYMENT_CANCELED");

  private final String code;

  EventType(String code) {
    this.code = code;
  }

  public String getCode() {
    return code;
  }

  public static EventType from(String raw) {
    ValidationAssert.requireNonBlank("eventType", raw);
    try {
      return EventType.valueOf(raw.trim());
    } catch (IllegalArgumentException e) {
      throw new IllegalArgumentException("Unsupported eventType: " + raw, e);
    }
  }
}

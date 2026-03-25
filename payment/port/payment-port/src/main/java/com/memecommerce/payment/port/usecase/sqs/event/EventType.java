package com.memecommerce.payment.port.usecase.sqs.event;

public enum EventType {
  PAYMENT_CONFIRMED("PAYMENT_CONFIRMED"),
  PAYMENT_REFUNDED("PAYMENT_REFUNDED"),
  PAYMENT_CANCELED("PAYMENT_CANCELED"),;

  private final String code;
  EventType(String code){
    this.code = code;
  }
  public static EventType from(String raw) {
    if (raw == null || raw.isBlank())
      throw new IllegalArgumentException("eventType is required");
    try {
      return EventType.valueOf(raw.trim());
    } catch (IllegalArgumentException e) {
      throw new IllegalArgumentException("Unsupported eventType: " + raw, e);
    }
  }

  public static void requireNonBlank(String name, String v) {
    if (v == null || v.isBlank())
      throw new IllegalArgumentException(name + " is required");
  }
}
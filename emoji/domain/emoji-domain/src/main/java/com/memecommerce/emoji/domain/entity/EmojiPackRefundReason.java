package com.memecommerce.emoji.domain.entity;

public enum EmojiPackRefundReason {
  CUSTOMER_REQUEST("CUSTOMER_REQUEST"),
  DUPLICATE_PAYMENT("DUPLICATE_PAYMENT"),
  PAYMENT_ERROR("PAYMENT_ERROR"),
  SERVICE_UNAVAILABLE("SERVICE_UNAVAILABLE"),
  POLICY_REFUND("POLICY_REFUND"),
  OTHER("OTHER");

  private final String code;

  EmojiPackRefundReason(String code) {
    this.code = code;
  }

  public String getCode() {
    return code;
  }

  public static EmojiPackRefundReason fromCode(String code) {
    if (code == null || code.isBlank()) {
      return null;
    }

    for (EmojiPackRefundReason value : values()) {
      if (value.code.equalsIgnoreCase(code)) {
        return value;
      }
    }

    throw new IllegalArgumentException("Invalid EmojiRefundReason code: " + code);
  }
}

package com.memecommerce.memeemoji.domain.entity;

import lombok.Getter;

@Getter
public enum MemeEmojiPackRefundReason {
  CUSTOMER_REQUEST("CUSTOMER_REQUEST"),
  DUPLICATE_PAYMENT("DUPLICATE_PAYMENT"),
  PAYMENT_ERROR("PAYMENT_ERROR"),
  SERVICE_UNAVAILABLE("SERVICE_UNAVAILABLE"),
  POLICY_REFUND("POLICY_REFUND"),
  OTHER("OTHER");

  private final String code;

  MemeEmojiPackRefundReason(String code) {
    this.code = code;
  }

  public String getCode() {
    return code;
  }

  public static MemeEmojiPackRefundReason fromCode(String code) {
    if (code == null || code.isBlank()) {
      return null;
    }

    for (MemeEmojiPackRefundReason value : values()) {
      if (value.code.equalsIgnoreCase(code)) {
        return value;
      }
    }

    throw new IllegalArgumentException("Invalid MemeEmojiRefundReason code: " + code);
  }
}

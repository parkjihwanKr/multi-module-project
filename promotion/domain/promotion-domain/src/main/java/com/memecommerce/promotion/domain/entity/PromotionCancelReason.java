package com.memecommerce.promotion.domain.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Locale;

public enum PromotionCancelReason {
  USER_REQUESTED("USER_REQUESTED"),
  PAYMENT_FAILED_REQUIRED("PAYMENT_FAILED_REQUIRED"),
  REFUND_FAILED_REQUIRED("REFUND_FAILED_REQUIRED"),
  PRODUCT_UNAVAILABLE("PRODUCT_UNAVAILABLE"),
  PAYMENT_FAILED("PAYMENT_FAILED"),
  POLICY_VIOLATION("POLICY_VIOLATION"),
  ADMIN_REJECTED("ADMIN_REJECTED"),
  ETC("ETC");

  private final String code;

  PromotionCancelReason(String code) {
    this.code = code;
  }

  @JsonValue
  public String getCode() {
    return code;
  }

  @JsonCreator
  public static PromotionCancelReason from(String value) {
    if (value == null || value.isBlank()) return null;
    String code = value.trim().toUpperCase(Locale.ROOT);

    for (PromotionCancelReason reason : values()) {
      if (reason.code.equals(code)) return reason;
    }

    return ETC;
  }
}

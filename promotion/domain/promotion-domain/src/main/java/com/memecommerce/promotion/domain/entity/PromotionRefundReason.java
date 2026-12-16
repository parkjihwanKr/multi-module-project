package com.memecommerce.promotion.domain.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Locale;

public enum PromotionRefundReason {
  USER_REQUESTED("USER_REQUESTED"),
  PRODUCT_UNAVAILABLE("PRODUCT_UNAVAILABLE"),
  PROMOTION_SUSPENDED("PROMOTION_SUSPENDED"),
  REFUND_FAILED("REFUND_FAILED"),
  REFUND_COMPENSATION_REQUIRED("REFUND_COMPENSATION_REQUIRED"),
  SYSTEM_ERROR("SYSTEM_ERROR"),
  ETC("ETC");

  private final String code;

  PromotionRefundReason(String code) { this.code = code; }

  @JsonValue
  public String getCode() { return code; }

  @JsonCreator
  public static PromotionRefundReason from(String value) {
    if (value == null || value.isBlank()) return null;
    String code = value.trim().toUpperCase(Locale.ROOT);
    for (PromotionRefundReason reason : values()) {
      if (reason.code.equals(code)) return reason;
    }
    return ETC;
  }
}

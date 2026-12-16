package com.memecommerce.promotion.domain.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import java.util.Locale;

public enum PromotionRejectReason {
  REQUESTER_IMAGE_NOT_APPROVED("REQUESTER_IMAGE_NOT_APPROVED"),
  ADMIN_IMAGE_POLICY_VIOLATION("ADMIN_IMAGE_POLICY_VIOLATION");

  private final String code;

  PromotionRejectReason(String code) {
    this.code = code;
  }

  @JsonValue
  public String getCode() {
    return code;
  }

  @JsonCreator
  public static PromotionRejectReason from(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    return fromCode(value);
  }

  public static PromotionRejectReason fromCode(String value) {
    if (value == null || value.isBlank()) {
      throw new PromotionCustomException(PromotionExceptionCode.REQUIRED_FIELDS, "rejectReason");
    }
    String code = value.trim().toUpperCase(Locale.ROOT);
    if ("USER_REQUESTED".equals(code)) {
      return REQUESTER_IMAGE_NOT_APPROVED;
    }
    if ("ADMIN_REJECTED".equals(code) || "POLICY_VIOLATION".equals(code)) {
      return ADMIN_IMAGE_POLICY_VIOLATION;
    }
    for (PromotionRejectReason reason : values()) {
      if (reason.code.equals(code)) {
        return reason;
      }
    }
    throw new PromotionCustomException(PromotionExceptionCode.INVALID_ARGUMENT, "rejectReason");
  }
}

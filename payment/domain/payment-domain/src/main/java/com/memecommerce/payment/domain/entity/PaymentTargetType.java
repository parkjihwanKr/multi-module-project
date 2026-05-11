package com.memecommerce.payment.domain.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.memecommerce.common.domain.DomainAssert;
import java.util.Locale;

public enum PaymentTargetType {
  ORDER("ORDER"),
  PROMOTION("PROMOTION"),
  MEME_EMOJI("MEME_EMOJI");

  private final String code;

  PaymentTargetType(String code) {
    this.code = code;
  }

  @JsonValue
  public String getCode() {
    return code;
  }

  @JsonCreator
  public static PaymentTargetType from(String value) {
    if (value == null || value.isBlank()) return ORDER;
    String normalized = value.trim().toUpperCase(Locale.ROOT);
    for (PaymentTargetType type : values()) {
      if (type.code.equals(normalized)) return type;
    }
    throw new IllegalArgumentException("Invalid payment target type: " + value);
  }

  public static String paymentId(PaymentTargetType targetType, String targetId) {
    DomainAssert.requireNonNull("targetType", targetType);
    DomainAssert.requireNonBlank("targetId", targetId);
    return targetType.getCode() + "#" + targetId;
  }
}

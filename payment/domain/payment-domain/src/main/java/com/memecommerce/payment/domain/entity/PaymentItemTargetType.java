package com.memecommerce.payment.domain.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import java.util.Locale;

public enum PaymentItemTargetType {
  ORDER("ORDER"),
  PRODUCT("PRODUCT"),
  PROMOTION_REGISTRATION("PROMOTION_REGISTRATION"),
  EMOJI("EMOJI"),
  MEME_EMOJI("MEME_EMOJI"),
  MEME_EMOJI_REGISTRATION("MEME_EMOJI_REGISTRATION");

  private final String code;

  PaymentItemTargetType(String code) {
    this.code = code;
  }

  @JsonValue
  public String getCode() {
    return code;
  }

  @JsonCreator
  public static PaymentItemTargetType from(String value) {
    if (value == null || value.isBlank()) return PRODUCT;
    String normalized = value.trim().toUpperCase(Locale.ROOT).replace('-', '_');
    if ("PROMOTION".equals(normalized)) return PROMOTION_REGISTRATION;
    for (PaymentItemTargetType type : values()) {
      if (type.code.equals(normalized)) return type;
    }
    throw new PaymentCustomException(PaymentExceptionCode.INVALID_TYPE, value);
  }
}

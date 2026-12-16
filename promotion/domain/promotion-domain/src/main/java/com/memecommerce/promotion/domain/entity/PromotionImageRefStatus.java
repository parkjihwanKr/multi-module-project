package com.memecommerce.promotion.domain.entity;

import java.util.Arrays;

public enum PromotionImageRefStatus {
  PENDING("PENDING"),
  APPROVED("APPROVED"),
  REJECTED("REJECTED");

  private final String code;

  PromotionImageRefStatus(String code) { this.code = code; }

  public String getCode() { return code; }

  public static PromotionImageRefStatus from(String code) {
    return Arrays.stream(values())
        .filter(value -> value.code.equalsIgnoreCase(code))
        .findFirst()
        .orElse(PENDING);
  }
}

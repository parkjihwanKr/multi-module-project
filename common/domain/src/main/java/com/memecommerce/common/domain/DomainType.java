package com.memecommerce.common.domain;

import java.util.Locale;

public enum DomainType {
  USER("USER"),
  ORDER("ORDER"),
  PRODUCT("PRODUCT"),
  SESSION("SESSION"),
  PAYMENT("PAYMENT"),
  FILE("FILE");

  private final String code;

  DomainType(String code) {
    this.code = code;
  }

  public String getCode() {
    return code;
  }

  public static DomainType fromString(String code) {
    if (code == null || code.isBlank()) {
      throw new IllegalArgumentException("도메인 타입은 필수입니다.");
    }

    String normalizedCode = code.trim().toUpperCase(Locale.ROOT);

    for (DomainType type : values()) {
      if (type.code.equals(normalizedCode)) {
        return type;
      }
    }

    throw new IllegalArgumentException("잘못된 도메인 타입입니다: " + code);
  }
}
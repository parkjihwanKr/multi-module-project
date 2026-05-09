package com.memecommerce.session.domain.entity;

import java.util.Arrays;
import lombok.Getter;

@Getter
public enum SessionType {
  WEB("WEB_PREFIX"),
  MOBILE("MOBILE_PREFIX");

  private final String code;

  SessionType(String code) {
    this.code = code;
  }

  public static SessionType from(String code) {
    return fromCode(code);
  }

  public static SessionType fromCode(String code) {
    if (code == null || code.isBlank()) {
      throw new IllegalArgumentException("sessionType is required.");
    }

    return Arrays.stream(values())
        .filter(type -> type.code.equals(code) || type.name().equalsIgnoreCase(code))
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException("unsupported sessionType: " + code));
  }

  public static String webCode() {
    return WEB.code;
  }
}

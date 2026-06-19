package com.memecommerce.user.domain.entity;

import java.util.Locale;
import lombok.Getter;

@Getter
public enum Gender {
  MALE("MALE"),
  FEMALE("FEMALE"),
  OTHER("OTHER"),
  UNKNOWN("UNKNOWN");

  private final String code;

  Gender(String code) {
    this.code = code;
  }

  public static Gender fromExternal(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }

    String normalized = value.trim().toUpperCase(Locale.ROOT);
    return switch (normalized) {
      case "MALE", "M" -> MALE;
      case "FEMALE", "F" -> FEMALE;
      case "OTHER" -> OTHER;
      default -> UNKNOWN;
    };
  }

  public static Gender fromCode(String code) {
    if (code == null || code.isBlank()) {
      return null;
    }

    String normalized = code.trim().toUpperCase(Locale.ROOT);
    for (Gender gender : values()) {
      if (gender.code.equals(normalized)) {
        return gender;
      }
    }
    return UNKNOWN;
  }
}

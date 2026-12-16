package com.memecommerce.reaction.domain.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Locale;

public enum ReactionTargetType {
  POST("POST"),
  COMMENT("COMMENT"),
  CATALOG_COMMENT("CATALOG_COMMENT");

  private final String code;

  ReactionTargetType(String code) {
    this.code = code;
  }

  @JsonValue
  public String getCode() {
    return code;
  }

  @JsonCreator
  public static ReactionTargetType from(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }

    String normalized = value.trim().toUpperCase(Locale.ROOT);
    for (ReactionTargetType targetType : values()) {
      if (targetType.code.equals(normalized)) {
        return targetType;
      }
    }
    throw new IllegalArgumentException("Unsupported reaction target type: " + value);
  }
}

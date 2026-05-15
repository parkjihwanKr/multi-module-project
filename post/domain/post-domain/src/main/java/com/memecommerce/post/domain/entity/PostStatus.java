package com.memecommerce.post.domain.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Locale;

public enum PostStatus {
  DRAFT("DRAFT"),
  PUBLISHED("PUBLISHED"),
  HIDDEN("HIDDEN");

  private final String code;

  PostStatus(String code) {
    this.code = code;
  }

  @JsonValue
  public String getCode() {
    return code;
  }

  @JsonCreator
  public static PostStatus from(String value) {
    if (value == null || value.isBlank()) {
      return PUBLISHED;
    }

    String normalized = value.trim().toUpperCase(Locale.ROOT);
    for (PostStatus status : values()) {
      if (status.code.equals(normalized)) {
        return status;
      }
    }

    if ("ACTIVE".equals(normalized)) {
      return PUBLISHED;
    }
    if ("PRIVATE".equals(normalized) || "INACTIVE".equals(normalized)) {
      return HIDDEN;
    }

    return PUBLISHED;
  }

  public boolean isPublicVisible() {
    return this == PUBLISHED;
  }
}

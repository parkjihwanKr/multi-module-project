package com.memecommerce.commerce.catalog.domain.entity;

import java.util.Locale;
import lombok.Getter;

@Getter
public enum CommerceCatalogStatus {
  PUBLIC("PUBLIC"),
  COMING_SOON("COMING_SOON"),
  SOLD_OUT("SOLD_OUT"),
  HIDDEN("HIDDEN"),
  DELETED("DELETED");

  private final String code;

  CommerceCatalogStatus(String code) {
    this.code = code;
  }

  public String getCode() {
    return code;
  }

  public boolean isVisible() {
    return this == PUBLIC || this == COMING_SOON || this == SOLD_OUT;
  }

  public boolean isSearchable() {
    return this == PUBLIC || this == COMING_SOON;
  }

  public boolean canTransitTo(CommerceCatalogStatus target) {
    if (target == null) {
      return false;
    }

    return switch (this) {
      case HIDDEN -> target == PUBLIC
          || target == COMING_SOON
          || target == SOLD_OUT
          || target == DELETED;

      case PUBLIC -> target == HIDDEN
          || target == COMING_SOON
          || target == SOLD_OUT
          || target == DELETED;

      case COMING_SOON -> target == PUBLIC
          || target == HIDDEN
          || target == DELETED;

      case SOLD_OUT -> target == PUBLIC
          || target == HIDDEN
          || target == DELETED;

      case DELETED -> false;
    };
  }

  public static CommerceCatalogStatus fromCode(String code) {
    if (code == null || code.isBlank()) {
      throw new IllegalArgumentException("Unsupported commerce catalog status: " + code);
    }

    String normalizedCode = code.trim().toUpperCase(Locale.ROOT);
    for (CommerceCatalogStatus status : values()) {
      if (status.code.equals(normalizedCode)) {
        return status;
      }
    }

    throw new IllegalArgumentException("Unsupported commerce catalog status: " + code);
  }

  public static CommerceCatalogStatus fromProductStatusCode(String statusCode) {
    if (statusCode == null || statusCode.isBlank()) {
      return HIDDEN;
    }

    return switch (statusCode.trim().toUpperCase(Locale.ROOT)) {
      case "ON_SALE", "ACTIVE" -> PUBLIC;
      case "COMING_SOON" -> COMING_SOON;
      case "SOLD_OUT" -> SOLD_OUT;
      case "DELETED" -> DELETED;
      default -> HIDDEN;
    };
  }

  public static CommerceCatalogStatus fromEmojiPackStatusCode(String statusCode) {
    if (statusCode == null || statusCode.isBlank()) {
      return HIDDEN;
    }

    return switch (statusCode.trim().toUpperCase(Locale.ROOT)) {
      case "ACTIVE" -> PUBLIC;
      case "DELETED" -> DELETED;
      default -> HIDDEN;
    };
  }

  public static CommerceCatalogStatus fromMemeEmojiPackStatusCode(String statusCode) {
    if (statusCode == null || statusCode.isBlank()) {
      return HIDDEN;
    }

    return switch (statusCode.trim().toUpperCase(Locale.ROOT)) {
      case "ACTIVE" -> PUBLIC;
      case "DELETED" -> DELETED;
      default -> HIDDEN;
    };
  }
}
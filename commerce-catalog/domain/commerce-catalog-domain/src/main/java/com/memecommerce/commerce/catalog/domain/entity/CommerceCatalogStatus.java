package com.memecommerce.commerce.catalog.domain.entity;

import java.util.Locale;
import lombok.Getter;

@Getter
public enum CommerceCatalogStatus {
  ACTIVE("ACTIVE"),
  ON_SALE("ON_SALE"),
  SALE_ENDED("SALE_ENDED"),
  SOLD_OUT("SOLD_OUT"),
  REVIEW_PENDING("REVIEW_PENDING"),
  REJECTED("REJECTED"),
  COMING_SOON("COMING_SOON"),
  DELETED("DELETED");

  private final String code;

  CommerceCatalogStatus(String code) {
    this.code = code;
  }

  public String getCode() {
    return code;
  }

  public boolean isVisible() {
    return this == ON_SALE || this == COMING_SOON;
  }

  public boolean isSearchable() {
    return this == ON_SALE || this == COMING_SOON;
  }

  public boolean canTransitTo(CommerceCatalogStatus target) {
    if (target == null) {
      return false;
    }

    return switch (this) {
      case REVIEW_PENDING, ACTIVE -> target == ON_SALE
          || target == REJECTED || target == COMING_SOON || target == DELETED;
      case COMING_SOON -> target == ON_SALE || target == REJECTED;
      case ON_SALE -> target == SALE_ENDED || target == REVIEW_PENDING
          || target == REJECTED || target == DELETED;
      case SALE_ENDED -> target == REVIEW_PENDING || target == DELETED;
      case SOLD_OUT -> target == SOLD_OUT;
      case REJECTED -> target == DELETED;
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
    return fromSourceStatusCode(statusCode);
  }

  public static CommerceCatalogStatus fromEmojiPackStatusCode(String statusCode) {
    return fromSourceStatusCode(statusCode);
  }

  public static CommerceCatalogStatus fromMemeEmojiPackStatusCode(String statusCode) {
    return fromSourceStatusCode(statusCode);
  }

  private static CommerceCatalogStatus fromSourceStatusCode(String statusCode) {
    return statusCode == null || statusCode.isBlank()
        ? REVIEW_PENDING : fromCode(statusCode);
  }
}

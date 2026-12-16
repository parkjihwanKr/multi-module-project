package com.memecommerce.commerce.catalog.domain.entity;

import java.util.Locale;
import lombok.Getter;

@Getter
public enum CommerceCatalogStatus {
  ACTIVE("ACTIVE"),
  ON_SALE("ON_SALE"),
  SALE_ENDED("SALE_ENDED"),
  TEMPORARILY_SOLD_OUT("TEMPORARILY_SOLD_OUT"),
  SOLD_OUT("SOLD_OUT"),
  REVIEW_PENDING("REVIEW_PENDING"),
  REGISTRATION_PENDING("REGISTRATION_PENDING"),
  REJECTED("REJECTED"),
  COMING_SOON("COMING_SOON"),
  POLICY_VIOLATION("POLICY_VIOLATION"),
  DELETED("DELETED");

  private final String code;

  CommerceCatalogStatus(String code) {
    this.code = code;
  }

  public String getCode() {
    return code;
  }

  public boolean isVisible() {
    return this == ON_SALE || this == COMING_SOON || this == TEMPORARILY_SOLD_OUT;
  }

  public boolean isSearchable() {
    return this == ON_SALE || this == COMING_SOON || this == TEMPORARILY_SOLD_OUT;
  }

  public boolean canTransitTo(CommerceCatalogStatus target) {
    if (target == null) {
      return false;
    }

    if (target == POLICY_VIOLATION) return this != DELETED;
    return switch (this) {
      case REVIEW_PENDING, ACTIVE -> target == REGISTRATION_PENDING || target == ON_SALE
          || target == REJECTED || target == COMING_SOON || target == DELETED;
      case REGISTRATION_PENDING -> target == ON_SALE || target == REJECTED
          || target == COMING_SOON || target == DELETED;
      case COMING_SOON -> target == ON_SALE || target == REJECTED;
      case ON_SALE -> target == TEMPORARILY_SOLD_OUT || target == SOLD_OUT || target == SALE_ENDED || target == REVIEW_PENDING
          || target == REJECTED || target == DELETED;
      case SALE_ENDED -> target == REVIEW_PENDING || target == DELETED;
      case TEMPORARILY_SOLD_OUT -> target == ON_SALE || target == SOLD_OUT || target == SALE_ENDED || target == REVIEW_PENDING || target == DELETED;
      case SOLD_OUT -> target == SOLD_OUT || target == ON_SALE || target == SALE_ENDED || target == DELETED;
      case REJECTED -> target == DELETED;
      case POLICY_VIOLATION, DELETED -> false;
    };
  }

  public static CommerceCatalogStatus fromCode(String code) {
    if (code == null || code.isBlank()) {
      throw new IllegalArgumentException("Unsupported commerce catalog status: " + code);
    }

    String normalizedCode = code.trim().toUpperCase(Locale.ROOT);
    // 기존 저장 데이터와 원본 밈모지 Outbox의 결제 대기 코드를 호환한다.
    if ("PAYMENT_PENDING".equals(normalizedCode)) return REGISTRATION_PENDING;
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

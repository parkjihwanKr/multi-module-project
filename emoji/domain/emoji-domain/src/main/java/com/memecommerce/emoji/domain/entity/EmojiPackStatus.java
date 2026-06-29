package com.memecommerce.emoji.domain.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import java.util.Locale;
import java.util.Set;

public enum EmojiPackStatus {
  ACTIVE("ACTIVE"),
  ON_SALE("ON_SALE"),
  REVIEW_PENDING("REVIEW_PENDING"),
  REJECTED("REJECTED"),
  COMING_SOON("COMING_SOON"),
  DELETED("DELETED"),
  REFUNDED("REFUNDED");

  private final String code;

  EmojiPackStatus(String code) {
    this.code = code;
  }

  @JsonValue
  public String getCode() {
    return code;
  }

  @JsonCreator
  public static EmojiPackStatus from(String value) {
    if (value == null) return REVIEW_PENDING;
    String normalized = value.trim().toUpperCase(Locale.ROOT);

    for (EmojiPackStatus status : values()) {
      if (status.code.equals(normalized)) return status;
    }

    if ("ONSALE".equals(normalized)) return ON_SALE;
    if ("PENDING_REVIEW".equals(normalized)) return REVIEW_PENDING;
    if ("COMINGSOON".equals(normalized)) return COMING_SOON;

    return REVIEW_PENDING;
  }

  public boolean canTransitTo(EmojiPackStatus target) {
    return switch (this) {
      case REVIEW_PENDING, ACTIVE ->
          target == ON_SALE
              || target == REJECTED
              || target == COMING_SOON
              || target == DELETED
              || target == REFUNDED;
      case COMING_SOON -> target == ON_SALE || target == REJECTED || target == REFUNDED;
      case ON_SALE ->
          target == REVIEW_PENDING
              || target == REJECTED
              || target == DELETED
              || target == REFUNDED;
      case REJECTED -> target == DELETED || target == REFUNDED;
      case DELETED, REFUNDED -> false;
    };
  }

  public boolean isPublicVisible() {
    return this == ON_SALE || this == COMING_SOON;
  }

  public static void isOnSale(EmojiPackStatus currentStatus) {
    if (!ON_SALE.equals(currentStatus)) {
      throw new EmojiCustomException(EmojiExceptionCode.INVALID_ARGUMENT);
    }
  }

  public static boolean isAvailableRestore(EmojiPackStatus previousStatus) {
    if (!previousStatus.equals(DELETED)) {
      throw new EmojiCustomException(EmojiExceptionCode.INVALID_ARGUMENT);
    }

    Set<EmojiPackStatus> availableSet = Set.of(ACTIVE, ON_SALE);
    for (EmojiPackStatus status : availableSet) {
      if (previousStatus.equals(status)) {
        return true;
      }
    }
    return false;
  }

  public static boolean isAvailableDelete(EmojiPackStatus requestStatus) {
    if (requestStatus.equals(DELETED)) {
      throw new EmojiCustomException(EmojiExceptionCode.INVALID_ARGUMENT);
    }

    Set<EmojiPackStatus> availableSet = Set.of(ACTIVE, ON_SALE);
    for (EmojiPackStatus status : availableSet) {
      if (requestStatus.equals(status)) {
        return true;
      }
    }
    return false;
  }
}

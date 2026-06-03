package com.memecommerce.promotion.domain.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import java.util.Locale;
import java.util.Set;

public enum PromotionStatus {
  PAYMENT_PENDING("PAYMENT_PENDING"),
  REQUESTED("REQUESTED"),
  ACTIVE("ACTIVE"),
  ENDED("ENDED"),
  REJECTED("REJECTED"),
  DELETED("DELETED");

  private final String code;

  PromotionStatus(String code) {
    this.code = code;
  }

  @JsonValue
  public String getCode() {
    return code;
  }

  @JsonCreator
  public static PromotionStatus from(String value) {
    if (value == null) return REQUESTED;
    String code = value.trim().toUpperCase(Locale.ROOT);

    for (PromotionStatus status : values()) {
      if (status.code.equals(code)) return status;
    }

    return REQUESTED;
  }

  public static PromotionStatus fromCode(String value) {
    if (value == null) throw new PromotionCustomException(PromotionExceptionCode.NOT_EXIST_STATUS);
    String code = value.trim().toUpperCase(Locale.ROOT);

    for (PromotionStatus status : values()) {
      if (status.code.equals(code)) return status;
    }

    return REQUESTED;
  }

  public static boolean isValid(String value) {
    if (value == null || value.isBlank()) return false;
    String code = value.trim().toUpperCase(Locale.ROOT);

    for (PromotionStatus status : values()) {
      if (status.code.equals(code)) return true;
    }

    return false;
  }

  public static void isCompleted(PromotionStatus status){
    Set<PromotionStatus> completedSet = Set.of(DELETED, REJECTED, ENDED);
    for (PromotionStatus promotionStatus : completedSet) {
      if (status.equals(promotionStatus))
        return;
    }
    // throw로 처리가 되버리면, 에러
    // throw new PromotionCustomException(PromotionExceptionCode.IS_NOT_COMPLETED_STATUS);
  }

  public static void isDisplayStatus(PromotionStatus status){
    Set<PromotionStatus> completedSet = Set.of(ENDED, ACTIVE);
    for (PromotionStatus promotionStatus : completedSet) {
      if (status.equals(promotionStatus))
        return;
    }
    throw new PromotionCustomException(PromotionExceptionCode.IS_NOT_DISPLAY_STATUS);
  }

  public static boolean isAvailableSoftDelete(PromotionStatus status) {
    Set<PromotionStatus> availableSet = Set.of(ENDED, REJECTED, DELETED);
    for (PromotionStatus promotionStatus : availableSet) {
      if (status.equals(promotionStatus))
        return true;
    }
    return false;
  }

  public static boolean isAvailableRestore(PromotionStatus status) {
    Set<PromotionStatus> availableSet = Set.of(DELETED);
    for (PromotionStatus promotionStatus : availableSet) {
      if (status.equals(promotionStatus))
        return true;
    }
    return false;
  }
}

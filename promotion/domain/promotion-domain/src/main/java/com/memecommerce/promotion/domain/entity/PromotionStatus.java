package com.memecommerce.promotion.domain.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import java.util.Locale;
import java.util.Set;

public enum PromotionStatus {
  PAYMENT_PENDING("PAYMENT_PENDING"),
  DRAFT_SUBMITTED("DRAFT_SUBMITTED"),
  SCHEDULED("SCHEDULED"),
  IN_PROGRESS("IN_PROGRESS"),
  ENDED("ENDED"),
  DRAFT_REJECTED("DRAFT_REJECTED"),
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
    if (value == null) return DRAFT_SUBMITTED;
    String code = value.trim().toUpperCase(Locale.ROOT);
    if ("REQUESTED".equals(code) || "REVIEW_PENDING".equals(code)) return DRAFT_SUBMITTED;
    if ("ACTIVE".equals(code)) return IN_PROGRESS;
    if ("REJECTED".equals(code)) return DRAFT_REJECTED;

    for (PromotionStatus status : values()) {
      if (status.code.equals(code)) return status;
    }

    return DRAFT_SUBMITTED;
  }

  public static PromotionStatus fromCode(String value) {
    if (value == null) throw new PromotionCustomException(PromotionExceptionCode.NOT_EXIST_STATUS);
    String code = value.trim().toUpperCase(Locale.ROOT);
    if ("REQUESTED".equals(code) || "REVIEW_PENDING".equals(code)) return DRAFT_SUBMITTED;
    if ("ACTIVE".equals(code)) return IN_PROGRESS;
    if ("REJECTED".equals(code)) return DRAFT_REJECTED;

    for (PromotionStatus status : values()) {
      if (status.code.equals(code)) return status;
    }

    return DRAFT_SUBMITTED;
  }

  public static boolean isValid(String value) {
    if (value == null || value.isBlank()) return false;
    String code = value.trim().toUpperCase(Locale.ROOT);

    for (PromotionStatus status : values()) {
      if (status.code.equals(code)) return true;
    }

    return false;
  }

  public static void isDisplayStatus(PromotionStatus status){
    Set<PromotionStatus> completedSet = Set.of(ENDED, IN_PROGRESS);
    for (PromotionStatus promotionStatus : completedSet) {
      if (status.equals(promotionStatus))
        return;
    }
    throw new PromotionCustomException(PromotionExceptionCode.IS_NOT_DISPLAY_STATUS);
  }

  public static boolean isAllowedPatchStatus(PromotionStatus status){
    return Set.of(DRAFT_SUBMITTED, DRAFT_REJECTED).contains(status);
  }

  public static boolean isAvailableSoftDelete(PromotionStatus status) {
    Set<PromotionStatus> availableSet = Set.of(ENDED, DRAFT_REJECTED, DELETED);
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

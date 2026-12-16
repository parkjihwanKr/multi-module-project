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
  FINALS_PENDING("FINALS_PENDING"),
  FINALS_REQUESTER_PENDING("FINALS_REQUESTER_PENDING"),
  REQUESTER_APPROVED("REQUESTER_APPROVED"),
  FINALS_REQUESTER_REJECTED("FINALS_REQUESTER_REJECTED"),
  FINALS_ADMIN_REJECTED("FINALS_ADMIN_REJECTED"),
  DRAFT_REJECTED("DRAFT_REJECTED"),
  COMING_SOON("COMING_SOON"),
  ACTIVE("ACTIVE"),
  CANCELLED("CANCELLED"),
  ENDED("ENDED"),
  DELETED("DELETED"),

  // 기존 DDB 데이터 역직렬화 호환용이며, 신규 상태 전이에는 사용하지 않는다.
  PAYMENT_COMPLETE("PAYMENT_COMPLETE"),
  IMAGE_SUBMITTED("IMAGE_SUBMITTED");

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
    if ("SCHEDULED".equals(code)) return COMING_SOON;
    if ("IN_PROGRESS".equals(code)) return ACTIVE;
    if ("PAYMENT_COMPLETE".equals(code)) return FINALS_PENDING;
    if ("IMAGE_SUBMITTED".equals(code)) return FINALS_REQUESTER_PENDING;
    if ("IMAGE_REJECTED".equals(code)) return FINALS_ADMIN_REJECTED;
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
    if ("SCHEDULED".equals(code)) return COMING_SOON;
    if ("IN_PROGRESS".equals(code)) return ACTIVE;
    if ("PAYMENT_COMPLETE".equals(code)) return FINALS_PENDING;
    if ("IMAGE_SUBMITTED".equals(code)) return FINALS_REQUESTER_PENDING;
    if ("IMAGE_REJECTED".equals(code)) return FINALS_ADMIN_REJECTED;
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

  public static void isDisplayStatus(PromotionStatus status) {
    Set<PromotionStatus> completedSet =
        Set.of(
            DRAFT_SUBMITTED,
            FINALS_PENDING,
            FINALS_REQUESTER_PENDING,
            REQUESTER_APPROVED,
            ENDED,
            ACTIVE);
    for (PromotionStatus promotionStatus : completedSet) {
      if (status.equals(promotionStatus)) return;
    }
    throw new PromotionCustomException(PromotionExceptionCode.IS_NOT_DISPLAY_STATUS);
  }

  public static boolean isAllowedPatchStatus(PromotionStatus status) {
    return Set.of(DRAFT_SUBMITTED, DRAFT_REJECTED, FINALS_REQUESTER_REJECTED, FINALS_ADMIN_REJECTED)
        .contains(status);
  }

  public static boolean isAvailableSoftDelete(PromotionStatus status) {
    Set<PromotionStatus> availableSet = Set.of(ENDED, CANCELLED, DRAFT_REJECTED, DELETED);
    for (PromotionStatus promotionStatus : availableSet) {
      if (status.equals(promotionStatus)) return true;
    }
    return false;
  }

  public static boolean isAvailableRestore(PromotionStatus status) {
    Set<PromotionStatus> availableSet = Set.of(DELETED);
    for (PromotionStatus promotionStatus : availableSet) {
      if (status.equals(promotionStatus)) return true;
    }
    return false;
  }
}

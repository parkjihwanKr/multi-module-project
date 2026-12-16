package com.memecommerce.memeemoji.domain.entity;

import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import java.util.Set;

public enum MemeEmojiPackStatus {
  REVIEW_PENDING("REVIEW_PENDING"),
  DRAFT_ADMIN_APPROVED("DRAFT_ADMIN_APPROVED"),
  DRAFT_ILLUSTRATOR_APPROVED("DRAFT_ILLUSTRATOR_APPROVED"),
  DRAFT_APPROVED("DRAFT_APPROVED"),
  FINAL_PENDING("FINAL_PENDING"),               // LEGACY
  FINAL_SUBMIT("FINAL_SUBMIT"),
  FINAL_ADMIN_APPROVED("FINAL_ADMIN_APPROVED"),
  FINAL_OWNER_APPROVED("FINAL_OWNER_APPROVED"),
  PAYMENT_PENDING("PAYMENT_PENDING"),
  PAYMENT_CONFIRMED("PAYMENT_CONFIRMED"),
  ACTIVE("ACTIVE"),                                   // LEGACY
  COMING_SOON("COMING_SOON"),
  ON_SALE("ON_SALE"),
  SALE_ENDED("SALE_ENDED"),
  DELETED("DELETED"),
  DRAFT_REJECTED("DRAFT_REJECTED"),                   // LEGACY
  FINAL_REJECTED("FINAL_REJECTED");                   // LEGACY

  private final String code;

  MemeEmojiPackStatus(String code) {
    this.code = code;
  }

  public String getCode() {
    return code;
  }

  public static MemeEmojiPackStatus fromCode(String code) {
    if (code == null || code.isBlank()) {
      return null;
    }

    for (MemeEmojiPackStatus value : values()) {
      if (value.code.equalsIgnoreCase(code)) {
        return value;
      }
    }

    throw new IllegalArgumentException("Invalid MemeEmojiStatus code: " + code);
  }

  // REVIEW_PENDING 상태일 때만 수정 가능하도록 변경
  public static void isAbleToPatch(MemeEmojiPackStatus beforeStatus) {
    Set<MemeEmojiPackStatus> patchableStatuses = Set.of(REVIEW_PENDING);

    if (patchableStatuses.contains(beforeStatus)) return;

    throw new MemeEmojiCustomException(
        MemeEmojiExceptionCode.NOT_ALLOW_TRANSIT_STATUS,
        beforeStatus == null ? null : beforeStatus.getCode());
  }

  public static boolean isAvailableDraftApproved(MemeEmojiPackStatus status){
    Set<MemeEmojiPackStatus> availableSet = Set.of(
        MemeEmojiPackStatus.REVIEW_PENDING,
        MemeEmojiPackStatus.DRAFT_ADMIN_APPROVED,
        MemeEmojiPackStatus.DRAFT_ILLUSTRATOR_APPROVED);
    return availableSet.contains(status);
  }

  public static boolean isAvailableDraftRejected(MemeEmojiPackStatus status){
    Set<MemeEmojiPackStatus> availableSet = Set.of(
        MemeEmojiPackStatus.REVIEW_PENDING,
        MemeEmojiPackStatus.DRAFT_ADMIN_APPROVED,
        MemeEmojiPackStatus.DRAFT_ILLUSTRATOR_APPROVED);
    return availableSet.contains(status);
  }

  public static boolean isAvailableSendToCatalogOutbox(MemeEmojiPackStatus beforeStatus){
    Set<MemeEmojiPackStatus> availableSet = Set.of(
        MemeEmojiPackStatus.DRAFT_ADMIN_APPROVED,
        MemeEmojiPackStatus.DRAFT_ILLUSTRATOR_APPROVED);
    return availableSet.contains(beforeStatus);
  }

  public static boolean isRejected(MemeEmojiPackStatus status) {
    return DRAFT_REJECTED.equals(status) || FINAL_REJECTED.equals(status);
  }
}

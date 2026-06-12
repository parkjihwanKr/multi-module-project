package com.memecommerce.memeemoji.domain.entity;

import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import java.util.Set;

public enum MemeEmojiPackStatus {
  REVIEW_PENDING("REVIEW_PENDING"),
  DRAFT_ADMIN_APPROVED("DRAFT_ADMIN_APPROVED"),
  DRAFT_ILLUSTRATOR_APPROVED("DRAFT_ILLUSTRATOR_APPROVED"),
  DRAFT_APPROVED("DRAFT_APPROVED"),
  FINAL_PENDING("FINAL_PENDING"),
  FINAL_ADMIN_APPROVED("FINAL_ADMIN_APPROVED"),
  FINAL_OWNER_APPROVED("FINAL_OWNER_APPROVED"),
  ACTIVE("ACTIVE"),
  DELETED("DELETED"),
  DRAFT_REJECTED("DRAFT_REJECTED"),
  FINAL_REJECTED("FINAL_REJECTED");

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

  public static void isAbleToPatch(MemeEmojiPackStatus beforeStatus) {
    Set<MemeEmojiPackStatus> patchableStatuses = Set.of(
        REVIEW_PENDING,
        DRAFT_ADMIN_APPROVED,
        DRAFT_ILLUSTRATOR_APPROVED,
        DRAFT_APPROVED,
        FINAL_PENDING,
        FINAL_ADMIN_APPROVED,
        FINAL_OWNER_APPROVED,
        ACTIVE);

    if (patchableStatuses.contains(beforeStatus)) {
      return;
    }

    throw new MemeEmojiCustomException(
        MemeEmojiExceptionCode.NOT_ALLOW_TRANSIT_STATUS,
        beforeStatus == null ? null : beforeStatus.getCode());
  }

  public static boolean isRejected(MemeEmojiPackStatus status) {
    return DRAFT_REJECTED.equals(status) || FINAL_REJECTED.equals(status);
  }
}

package com.memecommerce.memeemoji.domain.entity;

import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import java.util.Set;

public enum MemeEmojiStatus {
  PENDING("PENDING"),
  DRAFT_ADMIN_APPROVED("DRAFT_ADMIN_APPROVED"),
  DRAFT_ILLUSTRATOR_APPROVED("DRAFT_ILLUSTRATOR_APPROVED"),
  APPROVED("APPROVED"),
  FINAL_PENDING("FINAL_PENDING"),
  FINAL_ADMIN_APPROVED("FINAL_ADMIN_APPROVED"),
  FINAL_OWNER_APPROVED("FINAL_OWNER_APPROVED"),
  ACTIVE("ACTIVE"),
  DELETED("DELETED"),
  REJECTED("REJECTED");

  private final String code;

  MemeEmojiStatus(String code) {
    this.code = code;
  }

  public String getCode() {
    return code;
  }

  public static MemeEmojiStatus fromCode(String code) {
    if (code == null || code.isBlank()) {
      return null;
    }

    for (MemeEmojiStatus value : values()) {
      if (value.code.equalsIgnoreCase(code)) {
        return value;
      }
    }

    throw new IllegalArgumentException("Invalid MemeEmojiStatus code: " + code);
  }

  public static void isAbleToPatch(MemeEmojiStatus beforeStatus) {
    Set<MemeEmojiStatus> patchableStatuses = Set.of(
        PENDING,
        DRAFT_ADMIN_APPROVED,
        DRAFT_ILLUSTRATOR_APPROVED,
        APPROVED,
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
}

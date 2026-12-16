package com.memecommerce.memeemoji.domain.entity;

public enum MemeEmojiReviewStage {
  DRAFT_REVIEW("DRAFT_REVIEW");

  private final String code;

  MemeEmojiReviewStage(String code) {
    this.code = code;
  }

  public String getCode() {
    return code;
  }

  public static MemeEmojiReviewStage fromCode(String code) {
    if (code == null || code.isBlank()) {
      return null;
    }
    for (MemeEmojiReviewStage value : values()) {
      if (value.code.equalsIgnoreCase(code)) {
        return value;
      }
    }
    throw new IllegalArgumentException("Invalid MemeEmojiReviewStage code: " + code);
  }

  public static MemeEmojiReviewStage fromStatus(MemeEmojiPackStatus status) {
    if (MemeEmojiPackStatus.REVIEW_PENDING.equals(status)
        || MemeEmojiPackStatus.DRAFT_ADMIN_APPROVED.equals(status)
        || MemeEmojiPackStatus.DRAFT_ILLUSTRATOR_APPROVED.equals(status)) {
      return DRAFT_REVIEW;
    }
    return null;
  }
}

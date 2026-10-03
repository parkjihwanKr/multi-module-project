package com.memecommerce.memeemoji.domain.entity;

/** 최종안 제출 뒤 요청자 1차 승인과 관리자 2차 승인이 진행되는 단계다. */
public enum MemeEmojiFinalStage {
  FINAL_REVIEW("FINAL_REVIEW");

  private final String code;

  MemeEmojiFinalStage(String code) {
    this.code = code;
  }

  public String getCode() {
    return code;
  }

  public static MemeEmojiFinalStage fromCode(String code) {
    if (code == null || code.isBlank()) return null;
    for (MemeEmojiFinalStage value : values()) {
      if (value.code.equalsIgnoreCase(code)) return value;
    }
    throw new IllegalArgumentException("Invalid MemeEmojiFinalStage code: " + code);
  }

  public static MemeEmojiFinalStage fromStatus(MemeEmojiPackStatus status) {
    if (MemeEmojiPackStatus.FINAL_SUBMIT.equals(status)
        || MemeEmojiPackStatus.FINAL_ADMIN_APPROVED.equals(status)
        || MemeEmojiPackStatus.FINAL_OWNER_APPROVED.equals(status)) {
      return FINAL_REVIEW;
    }
    return null;
  }
}

package com.memecommerce.emoji.domain.entity;

import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;

public enum EmojiPackCommissionRejectReason {
  POLICY_VIOLATION,
  COPYRIGHT_CONCERN,
  QUALITY_ISSUE,
  BRAND_MISMATCH,
  OTHER;

  public String getCode() {
    return name();
  }

  public static EmojiPackCommissionRejectReason fromCode(String code) {
    if (code == null || code.isBlank()) {
      return null;
    }
    for (EmojiPackCommissionRejectReason reason : values()) {
      if (reason.getCode().equalsIgnoreCase(code.trim())) {
        return reason;
      }
    }
    throw new EmojiCustomException(EmojiExceptionCode.INVALID_ARGUMENT, "commissionRejectReason");
  }
}

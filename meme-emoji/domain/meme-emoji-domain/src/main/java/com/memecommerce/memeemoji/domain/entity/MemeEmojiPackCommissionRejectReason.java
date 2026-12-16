package com.memecommerce.memeemoji.domain.entity;

import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import lombok.Getter;

@Getter
public enum MemeEmojiPackCommissionRejectReason {
  POLICY_VIOLATION("POLICY_VIOLATION"),
  COPYRIGHT_CONCERN("COPYRIGHT_CONCERN"),
  QUALITY_ISSUE("QUALITY_ISSUE"),
  BRAND_MISMATCH("BRAND_MISMATCH"),
  OTHER("OTHER");

  private final String code;

  MemeEmojiPackCommissionRejectReason(String code) {
    this.code = code;
  }

  public String getCode() {
    return code;
  }

  public static MemeEmojiPackCommissionRejectReason fromCode(String code) {
    if (code == null || code.isBlank()) return null;

    for (MemeEmojiPackCommissionRejectReason value : values())
      if (value.code.equalsIgnoreCase(code)) return value;

    throw new MemeEmojiCustomException(MemeEmojiExceptionCode.REQUIRED_FIELDS, code);
  }
}

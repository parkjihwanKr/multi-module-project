package com.memecommerce.emoji.item.entitlement.port.usecase.query;

import lombok.Getter;

@Getter
public enum EmojiItemEntitlementFilter {
  EMOJI_ITEM("EMOJI_ITEM"),
  EMOJI("EMOJI"),
  MEME_EMOJI("MEME_EMOJI");

  private final String code;

  EmojiItemEntitlementFilter(String code) {
    this.code = code;
  }

  public String getCode() {
    return code;
  }

  public static EmojiItemEntitlementFilter from(String raw) {
    if (raw == null || raw.isBlank()) {
      return EMOJI_ITEM;
    }

    String normalized = raw.trim()
        .replace('-', '_')
        .toUpperCase();
    for (EmojiItemEntitlementFilter value : values()) {
      if (value.code.equals(normalized)) {
        return value;
      }
    }

    throw new IllegalArgumentException("지원하지 않는 이모지 아이템 type입니다: " + raw);
  }
}

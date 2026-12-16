package com.memecommerce.file.domain.entity;

import java.util.Locale;

public enum FileType {
  ROLE_DOC("role-doc"),
  POST_ASSET("post-asset"),
  PRODUCT_IMAGE("product-image"),
  PRODUCT_CERT("product-cert"),
  EMOJI_DRAFT_IMAGE("emoji-draft-image"),
  EMOJI_IMAGE("emoji-image"),
  MEME_EMOJI_IMAGE("meme-emoji-image"),
  PROMOTION_IMAGE("promotion-image"),
  PROFILE_IMAGE("profile-image"),
  ;
  private final String value;

  FileType(String value) {
    this.value = value;
  }

  public String value() {
    return value;
  }

  public static FileType from(String raw) {
    if (raw == null) return null;
    String v = raw.trim().toLowerCase(Locale.ROOT);
    for (FileType t : values()) {
      if (t.value.equals(v)) return t;
    }
    throw new IllegalArgumentException("Unknown fileType: " + raw);
  }

  public String toLowerCase(Locale locale) {
    return value.toLowerCase(locale).trim();
  }
}

package com.memecommerce.reaction.domain.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Locale;

public enum ReactionEmojiType {
  DEFAULT("DEFAULT"),
  MEME_EMOJI("MEME_EMOJI");

  private final String code;

  ReactionEmojiType(String code) {
    this.code = code;
  }

  @JsonValue
  public String getCode() {
    return code;
  }

  @JsonCreator
  public static ReactionEmojiType from(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }

    String normalized = value.trim().toUpperCase(Locale.ROOT);
    for (ReactionEmojiType emojiType : values()) {
      if (emojiType.code.equals(normalized)) {
        return emojiType;
      }
    }
    throw new IllegalArgumentException("Unsupported reaction emoji type: " + value);
  }
}

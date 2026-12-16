package com.memecommerce.file.infra.outbox.entity;

import java.util.Arrays;
import lombok.Getter;

@Getter
public enum FileOutboxReason {
  PRODUCT_CREATE_FAILED("PRODUCT_CREATE_FAILED"),
  PRODUCT_REPLACE_FAILED("PRODUCT_REPLACE_FAILED"),
  PRODUCT_DELETE_FAILED("PRODUCT_DELETE_FAILED"),

  POST_CREATE_FAILED("POST_CREATE_FAILED"),
  POST_REPLACE_FAILED("POST_REPLACE_FAILED"),
  POST_DELETE_FAILED("POST_DELETE_FAILED"),

  EMOJI_CREATE_FAILED("EMOJI_CREATE_FAILED"),
  EMOJI_REPLACE_FAILED("EMOJI_REPLACE_FAILED"),
  EMOJI_DELETE_FAILED("EMOJI_DELETE_FAILED"),

  MEME_EMOJI_CREATE_FAILED("MEME_EMOJI_CREATE_FAILED"),
  MEME_EMOJI_REPLACE_FAILED("MEME_EMOJI_REPLACE_FAILED"),
  MEME_EMOJI_DELETE_FAILED("MEME_EMOJI_DELETE_FAILED"),

  ROLE_PROOF_REPLACE_FAILED("ROLE_PROOF_REPLACE_FAILED"),
  USER_PROFILE_REPLACE_FAILED("USER_PROFILE_REPLACE_FAILED"),

  UNKNOWN("UNKNOWN");

  private final String code;

  FileOutboxReason(String code) {
    this.code = code;
  }

  public static FileOutboxReason from(String value) {
    if (value == null || value.isBlank()) {
      return UNKNOWN;
    }

    String normalized = value.trim();

    return Arrays.stream(values())
        .filter(
            reason ->
                reason.name().equalsIgnoreCase(normalized)
                    || reason.code.equalsIgnoreCase(normalized))
        .findFirst()
        .orElse(UNKNOWN);
  }
}

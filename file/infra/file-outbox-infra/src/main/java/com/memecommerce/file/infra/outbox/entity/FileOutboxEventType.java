package com.memecommerce.file.infra.outbox.entity;

import com.memecommerce.file.domain.exception.FileCustomException;
import java.util.Arrays;

public enum FileOutboxEventType {
  FILE_CLEANUP_REQUESTED,
  PRODUCT_DRAFT_CREATE,
  PRODUCT_DRAFT_CLEANUP,
  PRODUCT_DRAFT_PATCH,
  EMOJI_DRAFT_CREATE,
  EMOJI_DRAFT_PATCH,
  MEME_EMOJI_DRAFT_CREATE,
  MEME_EMOJI_DRAFT_PATCH,
  SUBMIT_MEME_EMOJI_PACK,
  FILE_UPLOAD_ONLY,
  PROMOTION_DRAFT_CREATE,
  PROMOTION_DRAFT_PATCH,
  PROMOTION_SUBMIT_FINAL_IMAGE,
  ROLE_PROOF_FILES_REPLACE,
  ;

  public static FileOutboxEventType from(String value) {
    if (value == null || value.isBlank()) {
      return FILE_CLEANUP_REQUESTED;
    }

    return Arrays.stream(values())
        .filter(type -> type.name().equalsIgnoreCase(value.trim()))
        .findFirst()
        .orElseThrow(
            () ->
                FileCustomException.invalidArgument(
                    "Unsupported file outbox event type: " + value));
  }
}

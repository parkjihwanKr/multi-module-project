package com.memecommerce.memeemoji.infra.export.validator;

import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.infra.ddb.schema.MemeEmojiDdbSchema;

public class MemeEmojiOutboundValidator {
  public void validateId(String id) {
    requireNonBlank(MemeEmojiDdbSchema.FIELD_ID, id);
  }

  public void validateOwnerSub(String ownerSub) {
    requireNonBlank(MemeEmojiDdbSchema.FIELD_OWNER_SUB, ownerSub);
  }

  private void requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.REQUIRED_FIELDS, fieldName);
    }
  }
}

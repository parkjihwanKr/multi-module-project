package com.memecommerce.emoji.infra.export.validator;

import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.infra.ddb.schema.EmojiDdbSchema;
import java.util.Set;

public class EmojiQueryOutboundValidator {
  public void validateId(String id) {
    requireNonBlank(EmojiDdbSchema.FIELD_ID, id);
  }

  public void validateOwnerSub(String ownerSub) {
    requireNonBlank(EmojiDdbSchema.FIELD_OWNER_SUB, ownerSub);
  }

  public void validateFindByIds(Set<String> ids) {
    if (ids == null) {
      throw new EmojiCustomException(EmojiExceptionCode.INVALID_ARGUMENT, "ids must not be null");
    }
  }
  
  private void requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new EmojiCustomException(EmojiExceptionCode.INVALID_ARGUMENT, fieldName);
    }
  }

  private void requireNonNull(String fieldName, Object value) {
    if (value == null) {
      throw new EmojiCustomException(EmojiExceptionCode.INVALID_ARGUMENT, fieldName);
    }
  }

  private void requirePositive(String fieldName, Long value) {
    if (value == null || value <= 0L) {
      throw new EmojiCustomException(EmojiExceptionCode.INVALID_ARGUMENT, fieldName);
    }
  }

  private static void requireText(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
  }
}

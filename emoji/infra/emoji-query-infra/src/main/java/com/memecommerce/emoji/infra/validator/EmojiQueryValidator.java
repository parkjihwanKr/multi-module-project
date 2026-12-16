package com.memecommerce.emoji.infra.validator;

import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.infra.ddb.schema.EmojiDdbSchema;
import com.memecommerce.emoji.port.usecase.query.GetEmojiSummaryQuery;
import java.util.Set;

public final class EmojiQueryValidator {
  public void validateOwnerSub(String ownerSub) {
    requireNonBlank(EmojiDdbSchema.FIELD_OWNER_SUB, ownerSub);
  }

  public void validateFindByIds(Set<String> ids) {
    if (ids == null) {
      throw new EmojiCustomException(EmojiExceptionCode.INVALID_ARGUMENT, "ids must not be null");
    }
  }

  public void validateGetSummaries(GetEmojiSummaryQuery query) {
    requireNonNull("query", query);
    requireNonNull("pageRequest", query.getPageRequest());
    Integer size = query.getSize();
    requireNonNull("pageRequest.size", size);
    requirePositive("pageRequest.size", size.longValue());
    if (query.isMine()) {
      requireNonBlank(EmojiDdbSchema.FIELD_OWNER_SUB, query.getOwnerSub());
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

}

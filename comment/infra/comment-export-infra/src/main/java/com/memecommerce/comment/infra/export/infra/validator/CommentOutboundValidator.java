package com.memecommerce.comment.infra.export.infra.validator;

import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import java.time.Instant;

public class CommentOutboundValidator {
  public void validateIdAndNow(String id, Instant now){
    requireNonBlank(id, CommentExceptionCode.VALIDATION_COMMENT_ID_REQUIRED);
    validateNow(now);
  }

  public void validateNow(Instant now) {
    if (now == null)
      throw new CommentCustomException(CommentExceptionCode.VALIDATION_TIMESTAMP_REQUIRED);
  }

  public void validateId(String id) {
    if (id == null || id.isEmpty())
      throw new CommentCustomException(CommentExceptionCode.NOT_FOUND);
  }


  private static void requireNonBlank(String value, CommentExceptionCode code) {
    if (value == null || value.isBlank()) {
      throw new CommentCustomException(code);
    }
  }
}

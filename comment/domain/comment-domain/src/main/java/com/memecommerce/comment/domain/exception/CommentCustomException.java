package com.memecommerce.comment.domain.exception;

import com.memecommerce.common.error.exception.BusinessException;

public class CommentCustomException extends BusinessException {
  private final CommentExceptionCode code;
  public CommentCustomException(CommentExceptionCode code) {
    super(code.getErrorCode(), code.getMessage(), code.getHttpStatus());
    this.code = code;
  }

  public CommentCustomException(CommentExceptionCode code, String customMessage) {
    super(code.getErrorCode(), customMessage, code.getHttpStatus());
    this.code = code;
  }

  public CommentExceptionCode getCode() {
    return code;
  }
}

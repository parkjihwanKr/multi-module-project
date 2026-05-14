package com.memecommerce.post.domain.exception;

import com.memecommerce.common.error.exception.BusinessException;

public class PostCustomException extends BusinessException {
  private final PostExceptionCode code;
  public PostCustomException(PostExceptionCode code) {
    super(code.getErrorCode(), code.getMessage(), code.getHttpStatus());
    this.code = code;
  }

  public PostCustomException(PostExceptionCode code, String customMessage) {
    super(code.getErrorCode(), customMessage, code.getHttpStatus());
    this.code = code;
  }

  public PostExceptionCode getCode() {
    return code;
  }
}

package com.memecommerce.reaction.domain.exception;

import com.memecommerce.common.error.exception.BusinessException;

public class ReactionCustomException extends BusinessException {
  private final ReactionExceptionCode code;
  public ReactionCustomException(ReactionExceptionCode code) {
    super(code.getErrorCode(), code.getMessage(), code.getHttpStatus());
    this.code = code;
  }

  public ReactionCustomException(ReactionExceptionCode code, String customMessage) {
    super(code.getErrorCode(), customMessage, code.getHttpStatus());
    this.code = code;
  }

  public ReactionExceptionCode getCode() {
    return code;
  }
}

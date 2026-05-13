package com.memecommerce.session.domain.exception;

import com.memecommerce.common.error.exception.BusinessException;

public class SessionCustomException extends BusinessException {
  private final SessionExceptionCode code;
  public SessionCustomException(SessionExceptionCode code) {
    super(code.getErrorCode(), code.getMessage(), code.getHttpStatus());
    this.code = code;
  }

  public SessionCustomException(SessionExceptionCode code, String customMessage) {
    super(code.getErrorCode(), customMessage, code.getHttpStatus());
    this.code = code;
  }

  public SessionExceptionCode getCode() {
    return code;
  }
}


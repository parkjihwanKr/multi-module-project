package com.memecommerce.session.domain.exception;

import com.memecommerce.common.error.exception.BusinessException;

public class SessionCustomException extends BusinessException {
  private final SessionExceptionCode code;

  public SessionCustomException(SessionExceptionCode code) {
    super(code.getErrorCode(), code.getMessage(), code.getHttpStatus());
    this.code = code;
  }

  public SessionCustomException(SessionExceptionCode code, String detail) {
    super(code.getErrorCode(), code.getMessage() + detail, code.getHttpStatus());
    this.code = code;
  }

  public SessionCustomException(SessionExceptionCode code, Throwable cause) {
    this(code);
    initCause(cause);
  }

  public SessionCustomException(SessionExceptionCode code, String detail, Throwable cause) {
    this(code, detail);
    initCause(cause);
  }

  public SessionExceptionCode getCode() {
    return code;
  }
}


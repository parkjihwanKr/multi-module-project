package com.memecommerce.user.domain.exception;

import com.memecommerce.common.error.exception.BusinessException;

public class UserCustomException extends BusinessException {
  private final UserExceptionCode code;

  public UserCustomException(UserExceptionCode code) {
    super(code.getErrorCode(), code.getMessage(), code.getHttpStatus());
    this.code = code;
  }

  public UserExceptionCode getCode() {
    return code;
  }

  public UserCustomException(UserExceptionCode code, String customMessage) {
    super(code.getErrorCode(), customMessage, code.getHttpStatus());
    this.code = code;
  }
}

package com.memecommerce.user.domain.exception;

import com.memecommerce.common.domain.exception.DomainException;

public class UserCustomException extends DomainException {
  private final UserExceptionCode code;

  public UserCustomException(UserExceptionCode code) {
    super(code.getErrorCode(), code.getMessage());
    this.code = code;
  }

  public UserExceptionCode getCode() {
    return code;
  }

  public UserCustomException(UserExceptionCode code, String customMessage) {
    super(code.getErrorCode(), customMessage);
    this.code = code;
  }
}
package com.memecommerce.user.domain.exception;

import com.memecommerce.common.exception.CustomException;

public class UserCustomException extends CustomException {

  public UserCustomException(UserExceptionCode e) {
    super(e.getHttpStatus(), e.getErrorCode(), e.getMessage());
  }

  public UserCustomException(UserExceptionCode e, String customMessage) {
    super(e.getHttpStatus(), e.getErrorCode(), customMessage);
  }
}
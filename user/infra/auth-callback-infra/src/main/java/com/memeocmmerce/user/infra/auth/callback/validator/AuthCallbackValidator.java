package com.memeocmmerce.user.infra.auth.callback.validator;

import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;

public class AuthCallbackValidator {
  public void validateSub(String sub){
    if (sub == null || sub.isEmpty())
      throw new UserCustomException(UserExceptionCode.NOT_EXIST_SUB);
  }
}

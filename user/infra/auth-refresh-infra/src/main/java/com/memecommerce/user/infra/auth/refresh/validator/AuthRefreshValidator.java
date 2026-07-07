package com.memecommerce.user.infra.auth.refresh.validator;

import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;

public class AuthRefreshValidator {
  public void validateSub(String sub){
    if (sub == null || sub.isEmpty())
      throw new UserCustomException(UserExceptionCode.NOT_FOUND);
  }
}

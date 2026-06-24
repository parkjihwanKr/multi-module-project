package com.memecommerce.user.infra.export.validator;

import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;

public class UserOutboundValidator {

  public void validateSub(String sub){
    if (sub == null || sub.isEmpty())
      throw new UserCustomException(UserExceptionCode.REQUIRED_FILES, sub);
  }

  public void validateRole(String role){
    if (role == null || role.isEmpty())
      throw new UserCustomException(UserExceptionCode.REQUIRED_FILES, role);
  }
}

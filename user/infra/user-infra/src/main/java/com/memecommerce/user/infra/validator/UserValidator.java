package com.memecommerce.user.infra.validator;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.user.infra.constants.UserDdbConstants;

public class UserValidator {

  public void validateSub(String sub) {
    ValidationAssert.requireNonBlank(UserDdbConstants.FIELD_SUB, sub);
  }

  public void validateRole(String role) {
    ValidationAssert.requireNonBlank(UserDdbConstants.FIELD_ROLE, role);
  }

}

package com.memecommerce.user.infra.validator;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.infra.constants.UserDdbConstants;
import com.memecommerce.user.port.usecase.general.command.PatchUserCommand;
import java.time.Instant;

public class UserValidator {

  public void validateSub(String sub) {
    ValidationAssert.requireNonBlank(UserDdbConstants.FIELD_SUB, sub);
  }

  public void validateRole(String role) {
    ValidationAssert.requireNonBlank(UserDdbConstants.FIELD_ROLE, role);
  }

  public void validateNickname(String nickname) {
    ValidationAssert.requireNonBlank(UserDdbConstants.FIELD_NICKNAME, nickname);
  }

  public void validateUser(User user) {
    ValidationAssert.requireNonNull("user", user);
    validateSub(user.getSub());
  }

  public void validatePatchCommand(PatchUserCommand command, Instant now) {
    ValidationAssert.requireNonNull("command", command);
    ValidationAssert.requireNonNull(UserDdbConstants.FIELD_UPDATED_AT, now);
    validateSub(command.getSub());
  }

  public void validateTouchLastLogin(User user, Instant now) {
    validateUser(user);
    ValidationAssert.requireNonNull(UserDdbConstants.FIELD_LAST_LOGIN_AT, now);
  }

}

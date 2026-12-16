package com.memecommerce.user.infra.validator;

import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.port.usecase.command.PatchUserCommand;
import java.time.Instant;

public class UserValidator {

  public void validateSub(String sub) {
    // InfraValidator.requireNonBlankInfraField(UserDdbConstants.FIELD_SUB, sub);
  }

  public void validateRole(String role) {
    // InfraValidator.requireNonBlankInfraField(UserDdbConstants.FIELD_ROLE, role);
  }

  public void validateNickname(String nickname) {
    // InfraValidator.requireNonBlankInfraField(UserDdbConstants.FIELD_NICKNAME, nickname);
  }

  public void validateUser(User user) {
    validateSub(user.getSub());
  }

  public void validatePatchCommand(PatchUserCommand command, Instant now) {
    validateSub(command.getSub());
  }
}

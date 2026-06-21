package com.memecommerce.user.export.service;

import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.export.usecase.command.PatchUserCommand;
import com.memecommerce.user.export.usecase.command.PatchUserRoleCommand;
import com.memecommerce.user.export.usecase.command.PostConfirmUserCommand;

public interface UserServiceV1 {
  User get(String sub);
  User touchLastLogin(String sub);
  String getNickname(String sub);
  User patchRole(PatchUserRoleCommand command);
  void validateUserOrThrow(String sub);
  void postConfirm(PostConfirmUserCommand command);
  User findBySub(String sub);
  boolean isNicknameAvailable(String nickname);
  User patch(PatchUserCommand command);
  void softDelete(String sub);
  void restore(String sub);
}

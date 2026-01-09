package com.memecommerce.user.port.service;

import com.memecommerce.user.domain.converter.UserPatchSpec;
import com.memecommerce.user.domain.dto.PatchRoleResult;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.port.snapshot.UserSnapshot;

public interface UserServiceV1 {
  User getUserInfo(String sub);
  void touchLastLogin(String sub);
  User patchMyInfo(String sub, UserPatchSpec spec);
  String getNickname(String sub);
  PatchRoleResult patchRoleAndReturn(String sub, String requestRole);
  String isAllowedRoleAndGetNickname(String sub);
  String getPubId(String sub);
  void validateUserOrThrow(String sub);
  void validateSellerOrAdminOrThrow(String sub);
  UserSnapshot getUserSnapshot(String sub);
}

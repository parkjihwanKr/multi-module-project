package com.memecommerce.user.domain.service;

import com.memecommerce.user.domain.converter.UserPatchSpec;
import com.memecommerce.user.domain.dto.PatchRoleResult;
import com.memecommerce.user.domain.entity.User;

public interface UserServiceV1 {
  User getUserInfo(String sub);
  void touchLastLogin(String sub);
  User patchMyInfo(String sub, UserPatchSpec spec);
  String getNickname(String sub);
  PatchRoleResult patchRoleAndReturn(String sub, String requestRole);
  String isAllowedRoleAndGetNickname(String sub);
  String getPubId(String sub);
}

package com.memecommerce.user.domain.service;

import com.memecommerce.user.domain.dto.PatchRoleResult;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.entity.UserView;

public interface UserServiceV1 {
  UserView getUserInfo(String sub);
  void touchLastLogin(String sub);
  User patchMyInfo(String sub, UserView userView);
  String getNickname(String sub);
  PatchRoleResult patchRoleAndReturn(String sub, String requestRole);
  String isAllowedRoleAndGetNickname(String sub);
  String getPubId(String sub);
}

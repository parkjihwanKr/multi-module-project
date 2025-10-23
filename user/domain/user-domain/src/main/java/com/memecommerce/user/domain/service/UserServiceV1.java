package com.memecommerce.user.domain.service;

import com.memecommerce.user.domain.dto.PatchRoleResult;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.entity.UserView;

public interface UserServiceV1 {
  void saveOne(User user);
  boolean exist(String sub);
  UserView getUserInfo(String sub);
  void touchLastLogin(String sub);
  User patchMyInfo(String sub, UserView userView);
  String getNickname(String sub);
  PatchRoleResult patchRoleAndReturn(String sub, String requestRole);
}

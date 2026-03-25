package com.memecommerce.user.port.service;

import com.memecommerce.user.domain.converter.UserPatchSpec;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.port.usecase.general.query.PostConfirmUserQuery;
import com.memecommerce.user.port.usecase.general.request.PatchUserRequest;
import com.memecommerce.user.port.usecase.general.request.PostConfirmRequest;
import com.memecommerce.user.port.usecase.general.result.UserResult;

public interface UserServiceV1 {
  UserResult getUserInfo(String sub);
  void touchLastLogin(String sub);
  UserResult patchMyInfo(PatchUserRequest request);
  String getNickname(String sub);
  User requestPatchRoleAndReturn(String sub, String requestRole);
  void validateUserOrThrow(String sub);
  User postConfirmAndReturn(PostConfirmRequest request, String providerName);
  User findBySub(String sub);
}

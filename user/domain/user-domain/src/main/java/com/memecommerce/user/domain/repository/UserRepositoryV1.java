package com.memecommerce.user.domain.repository;

import com.memecommerce.user.domain.dto.PatchRoleResult;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.entity.UserView;
import java.time.Instant;
import java.util.Optional;

public interface UserRepositoryV1{
  Optional<User> findBySub(String sub);
  void updateLastLoginAt(String sub, Instant at);
  User patchMyInfo(String sub, UserView userView);
  String getNicknameBySubOrThrow(String sub);
  PatchRoleResult patchRoleAndReturn(String sub, String requestRole);
  User getUser(String sub);
  String getPubIdBySubOrThrow(String sub);
}

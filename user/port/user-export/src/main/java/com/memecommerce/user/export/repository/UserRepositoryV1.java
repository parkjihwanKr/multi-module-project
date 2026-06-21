package com.memecommerce.user.export.repository;

import com.memecommerce.user.domain.converter.UserPatchSpec;
import com.memecommerce.user.domain.entity.User;
import java.util.Optional;

public interface UserRepositoryV1{
  Optional<User> findBySub(String sub);
  void updateLastLoginAt(User user);
  User patchMyInfo(String sub, UserPatchSpec spec);
  String getNicknameBySubOrThrow(String sub);
  User patchRoleAndReturn(String sub, String requestRole);
  User getUser(String sub);
  String getPubIdBySubOrThrow(String sub);
  void save(User user);
}

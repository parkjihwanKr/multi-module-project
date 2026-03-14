package com.memecommerce.user.port.repository;

import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.port.usecase.general.query.PatchUserQuery;

public interface UserAtomicRepositoryV1 {
  void save(User user);
  void updateLastLoginAt(User user);
  User patch(PatchUserQuery query);
  User patchRoleAndReturn(String sub, String requestRole);
}

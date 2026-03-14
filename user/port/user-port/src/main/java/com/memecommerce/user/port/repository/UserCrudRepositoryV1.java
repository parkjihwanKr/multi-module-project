package com.memecommerce.user.port.repository;

import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.port.usecase.general.query.PatchUserQuery;
import java.util.Optional;

public interface UserCrudRepositoryV1 {
  Optional<User> findBySub(String sub);
  User getUser(String sub);
  String getNicknameBySubOrThrow(String sub);
  String getPubIdBySubOrThrow(String sub);
}

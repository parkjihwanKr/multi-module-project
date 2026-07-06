package com.memecommerce.user.port.repository;

import com.memecommerce.user.domain.entity.User;
import java.util.List;
import java.util.Optional;

public interface UserQueryRepositoryV1 {
  Optional<User> findBySub(String sub);
  Optional<User> findProfileBySub(String sub);
  User getUser(String sub);
  String getNicknameBySubOrThrow(String sub);
  String getPubIdBySubOrThrow(String sub);
  List<User> findAllAdmin(String role);
  boolean isNicknameAvailable(String nickname);
}

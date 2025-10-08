package com.memecommerce.user.domain.repository;

import com.memecommerce.user.domain.entity.User;
import java.time.Instant;
import java.util.Optional;

public interface UserRepositoryV1{
  void saveOne(User user);
  User updateOne(User user);
  Optional<User> findBySub(String sub);
  void updateLastLoginAt(String sub, Instant at);
  boolean insertOnly(User user);
}

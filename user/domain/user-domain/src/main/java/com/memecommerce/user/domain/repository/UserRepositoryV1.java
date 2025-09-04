package com.memecommerce.user.domain.repository;

import com.memecommerce.user.domain.entity.Role;
import com.memecommerce.user.domain.entity.User;
import java.time.Instant;
import java.util.Optional;

public interface UserRepositoryV1{
  void saveOne(User user);
  Optional<User> findById(String userId, String dataType);
  Optional<User> findByEmail(String email);
  Optional<User> findBySubAndRole(String sub, Role role);
  void updateLastLoginAt(String userId, Role role, Instant at);
  boolean insertOnly(User user);
}

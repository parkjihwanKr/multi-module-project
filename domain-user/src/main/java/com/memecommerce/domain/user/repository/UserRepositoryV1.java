package com.memecommerce.domain.user.repository;

import com.memecommerce.domain.user.entity.User;
import java.util.Optional;
import java.util.UUID;

public interface UserRepositoryV1{
  void saveOne(User user);
  Optional<User> findById(String userId, String dataType);
  boolean insertOnly(User user);
}

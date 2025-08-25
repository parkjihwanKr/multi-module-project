package com.memecommerce.user.domain.service;

import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.entity.UserView;
import java.util.UUID;

public interface UserServiceV1 {
  void saveOne(User user);
  UserView getUserInfo(UUID userId, String dataType);
  void touchLastLogin(String sub);
}

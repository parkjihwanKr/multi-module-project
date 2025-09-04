package com.memecommerce.user.domain.service;

import com.memecommerce.user.domain.entity.Role;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.entity.UserView;
import java.util.UUID;

public interface UserServiceV1 {
  void saveOne(User user);
  UserView getUserInfo(String sub, Role role);
  void touchLastLogin(String sub, Role role);
}

package com.memecommerce.user.domain.service;

import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.entity.UserView;

public interface UserServiceV1 {
  void saveOne(User user);
  UserView getUserInfo(String sub);
  void touchLastLogin(String sub);
}

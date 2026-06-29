package com.memecommerce.user.app.cognito;

import com.memecommerce.user.auth.contract.app.PostAuthenticationApplicationServiceV1;
import com.memecommerce.user.auth.contract.usecase.response.TouchLastLoginUserResponse;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.port.service.UserServiceV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class PostAuthenticationTriggerApplicationServiceImplV1
    implements PostAuthenticationApplicationServiceV1 {

  private final UserServiceV1 userService;

  @Override
  public TouchLastLoginUserResponse touchLastLogin(String sub) {
    User user = userService.touchLastLogin(sub);
    return TouchLastLoginUserResponse.from(user);
  }
}

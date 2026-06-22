package com.memecommerce.user.auth.contract.app;

import com.memecommerce.user.auth.contract.usecase.response.TouchLastLoginUserResponse;

public interface PostAuthenticationApplicationServiceV1 {
  TouchLastLoginUserResponse touchLastLogin(String sub);
}

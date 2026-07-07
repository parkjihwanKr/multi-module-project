package com.memecommerce.user.auth.contract.app;

import com.memecommerce.user.auth.contract.usecase.response.LogoutResponse;

public interface AuthLogoutApplicationServiceV1 {
  LogoutResponse logout(String sessionId);
}

package com.memecommerce.user.auth.contract.app;

import com.memecommerce.user.auth.contract.usecase.request.AuthCallbackRequest;
import com.memecommerce.user.auth.contract.usecase.response.AuthCallbackResponse;
import com.memecommerce.user.auth.contract.usecase.response.LogoutResponse;
import com.memecommerce.user.auth.contract.usecase.response.RefreshResponse;

public interface AuthApplicationServiceV1
    extends PostConfirmationApplicationServiceV1, PostAuthenticationApplicationServiceV1 {
  AuthCallbackResponse callbackHostUi(AuthCallbackRequest request);
  LogoutResponse logout(String sessionId);
  RefreshResponse refresh(String sessionId);
}

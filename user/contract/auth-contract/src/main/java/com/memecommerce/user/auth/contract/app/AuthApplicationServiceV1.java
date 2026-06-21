package com.memecommerce.user.auth.contract.app;

import com.memecommerce.user.auth.contract.usecase.request.AuthCallbackRequest;
import com.memecommerce.user.auth.contract.usecase.request.PostConfirmRequest;
import com.memecommerce.user.auth.contract.usecase.response.AuthCallbackResponse;
import com.memecommerce.user.auth.contract.usecase.response.LogoutResponse;
import com.memecommerce.user.auth.contract.usecase.response.RefreshResponse;
import com.memecommerce.user.auth.contract.usecase.response.TouchLastLoginUserResponse;

public interface AuthApplicationServiceV1 {
  void postConfirm(PostConfirmRequest request);
  AuthCallbackResponse callbackHostUi(AuthCallbackRequest request);
  LogoutResponse logout(String sessionId);
  RefreshResponse refresh(String sessionId);
  TouchLastLoginUserResponse touchLastLogin(String sub);
}

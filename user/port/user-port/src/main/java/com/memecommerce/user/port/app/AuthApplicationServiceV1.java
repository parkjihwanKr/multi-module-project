package com.memecommerce.user.port.app;

import com.memecommerce.user.port.usecase.general.request.AuthCallbackRequest;
import com.memecommerce.user.port.usecase.general.request.PostConfirmRequest;
import com.memecommerce.user.port.usecase.general.request.RefreshRequest;
import com.memecommerce.user.port.usecase.general.response.AuthCallbackResponse;
import com.memecommerce.user.port.usecase.general.response.LogoutResponse;
import com.memecommerce.user.port.usecase.general.response.RefreshResponse;

public interface AuthApplicationServiceV1 {
  void postConfirm(PostConfirmRequest request);
  AuthCallbackResponse callbackHostUi(AuthCallbackRequest request);
  LogoutResponse logout(String sessionId);
  RefreshResponse refresh(RefreshRequest request);
  void warmup();
}

package com.memecommerce.user.port.service;

import com.memecommerce.user.port.usecase.general.request.AuthCallbackRequest;
import com.memecommerce.user.port.usecase.general.request.LogoutRequest;
import com.memecommerce.user.port.usecase.general.request.RefreshTokenRequest;
import com.memecommerce.user.port.usecase.general.result.AuthCallbackExchangeResult;
import com.memecommerce.user.port.usecase.general.result.LogoutResult;
import com.memecommerce.user.port.usecase.general.result.RefreshTokenResult;

public interface AuthServiceV1 {
  AuthCallbackExchangeResult callbackHostedUi(AuthCallbackRequest request);
  RefreshTokenResult refresh(RefreshTokenRequest request);
  LogoutResult logout(LogoutRequest request);
  void warmup();
}

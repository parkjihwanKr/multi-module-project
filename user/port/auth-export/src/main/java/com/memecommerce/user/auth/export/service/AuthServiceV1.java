package com.memecommerce.user.auth.export.service;

import com.memecommerce.user.auth.contract.usecase.request.AuthCallbackRequest;
import com.memecommerce.user.auth.export.usecase.request.LogoutRequest;
import com.memecommerce.user.auth.export.usecase.request.RefreshTokenRequest;
import com.memecommerce.user.port.auth.usecase.result.AuthCallbackExchangeResult;
import com.memecommerce.user.port.auth.usecase.result.LogoutResult;
import com.memecommerce.user.port.auth.usecase.result.RefreshTokenResult;

public interface AuthServiceV1 {
  AuthCallbackExchangeResult callbackHostedUi(AuthCallbackRequest request);
  RefreshTokenResult refresh(RefreshTokenRequest request);
  LogoutResult logout(LogoutRequest request);
}

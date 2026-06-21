package com.memecommerce.user.auth.export.client;

import com.memecommerce.user.auth.export.usecase.request.cognito.CognitoRefreshRequest;
import com.memecommerce.user.auth.export.usecase.request.cognito.CognitoRevokeRequest;
import com.memecommerce.user.auth.export.usecase.request.cognito.CognitoTokenRequest;
import com.memecommerce.user.auth.export.result.TokenBundle;

public interface CognitoTokenClient {
  TokenBundle exchangeAuthCode(CognitoTokenRequest request);
  TokenBundle refresh(CognitoRefreshRequest request);
  void revoke(CognitoRevokeRequest request);
}

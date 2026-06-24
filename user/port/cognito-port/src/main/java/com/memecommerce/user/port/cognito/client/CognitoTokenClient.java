package com.memecommerce.user.port.cognito.client;

import com.memecommerce.user.port.cognito.usecase.request.CognitoRefreshRequest;
import com.memecommerce.user.port.cognito.usecase.request.CognitoRevokeRequest;
import com.memecommerce.user.port.cognito.usecase.request.CognitoTokenRequest;
import com.memecommerce.user.port.cognito.result.TokenBundle;

public interface CognitoTokenClient {
  TokenBundle exchangeAuthCode(CognitoTokenRequest request);
  TokenBundle refresh(CognitoRefreshRequest request);
  void revoke(CognitoRevokeRequest request);
}

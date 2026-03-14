package com.memecommerce.user.infra.cognito;

import com.memecommerce.user.port.usecase.cognito.request.CognitoRefreshRequest;
import com.memecommerce.user.port.usecase.cognito.request.CognitoRevokeRequest;
import com.memecommerce.user.port.usecase.cognito.request.CognitoTokenRequest;
import java.net.URI;

public interface CognitoTokenClient {
  TokenBundle exchangeAuthCode(CognitoTokenRequest request);
  TokenBundle refresh(CognitoRefreshRequest request);
  void revoke(CognitoRevokeRequest request);
  void warmup(URI oidcConfigUri);
}
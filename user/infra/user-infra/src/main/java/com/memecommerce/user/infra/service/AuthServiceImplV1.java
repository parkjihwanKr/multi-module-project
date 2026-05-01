package com.memecommerce.user.infra.service;

import com.memecommerce.common.web.cognito.CognitoConstants;
import com.memecommerce.common.web.cognito.CognitoHttpClients;
import com.memecommerce.common.web.utils.JwtUtils;
import com.memecommerce.user.infra.cognito.CognitoTokenClient;
import com.memecommerce.user.infra.cognito.TokenBundle;
import com.memecommerce.user.infra.env.EnvProvider;
import com.memecommerce.user.infra.env.EnvVars;
import com.memecommerce.user.port.service.AuthServiceV1;
import com.memecommerce.user.port.usecase.cognito.request.CognitoRefreshRequest;
import com.memecommerce.user.port.usecase.cognito.request.CognitoRevokeRequest;
import com.memecommerce.user.port.usecase.cognito.request.CognitoTokenRequest;
import com.memecommerce.user.port.usecase.general.request.AuthCallbackRequest;
import com.memecommerce.user.port.usecase.general.request.LogoutRequest;
import com.memecommerce.user.port.usecase.general.request.RefreshTokenRequest;
import com.memecommerce.user.port.usecase.general.result.AuthCallbackExchangeResult;
import com.memecommerce.user.port.usecase.general.result.LogoutResult;
import com.memecommerce.user.port.usecase.general.result.RefreshTokenResult;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class AuthServiceImplV1 implements AuthServiceV1 {

  private static final int DEFAULT_REFRESH_TTL_SEC = 2592000;
  private static final String DEFAULT_REDIRECT_AFTER_LOGIN = "https://dev.baegobiseu.com/";
  private static final String DEFAULT_REDIRECT_AFTER_LOGOUT = "https://dev.baegobiseu.com/";

  private final EnvProvider env;
  private final EnvVars envVars;
  private final CognitoTokenClient cognitoTokenClient;

  @Override
  public AuthCallbackExchangeResult callbackHostedUi(AuthCallbackRequest request) {
    Map<String, String> qp = Optional.ofNullable(request.getQueryParams()).orElse(Map.of());

    String err = trimToNull(qp.get("error"));
    if (err != null) {
      String desc = Optional.ofNullable(trimToNull(qp.get("error_description"))).orElse(err);
      return AuthCallbackExchangeResult.forbidden("Cognito callback error: " + desc);
    }

    String code = trimToNull(qp.get("code"));
    if (isBlank(code)) {
      return AuthCallbackExchangeResult.badRequest("code is required");
    }

    String domain = trimToNull(env.get(CognitoConstants.COGNITO_DOMAIN));
    String clientId = trimToNull(env.get(CognitoConstants.COGNITO_CLIENT_ID));
    String clientSecret = trimToNull(env.get(CognitoConstants.COGNITO_CLIENT_SECRET));
    String redirectUri = trimToNull(env.get(CognitoConstants.REDIRECT_URI));
    String redirectAfterLogin =
        Optional.ofNullable(trimToNull(env.get(CognitoConstants.REDIRECT_AFTER_LOGIN)))
            .orElse(DEFAULT_REDIRECT_AFTER_LOGIN);
    String cookieDomain = trimToNull(env.get(CognitoConstants.COOKIE_DOMAIN));
    String refreshTtlSecStr =
        Optional.ofNullable(trimToNull(env.get(CognitoConstants.REFRESH_TTL_SEC)))
            .orElse(Integer.toString(DEFAULT_REFRESH_TTL_SEC));

    List<String> missing = new ArrayList<>();
    if (isBlank(domain)) {
      missing.add(CognitoConstants.COGNITO_DOMAIN);
    }
    if (isBlank(clientId)) {
      missing.add(CognitoConstants.COGNITO_CLIENT_ID);
    }
    if (isBlank(redirectUri)) {
      missing.add(CognitoConstants.REDIRECT_URI);
    }

    if (!missing.isEmpty()) {
      return AuthCallbackExchangeResult.badRequest(
          "missing required env: " + String.join(",", missing));
    }

    String tokenEndpoint = CognitoHttpClients.tokenUri(domain).toString();

    final TokenBundle tokens;
    try {
      tokens =
          cognitoTokenClient.exchangeAuthCode(
              CognitoTokenRequest.of(tokenEndpoint, clientId, clientSecret, redirectUri, code));
    } catch (IllegalArgumentException e) {
      return AuthCallbackExchangeResult.badRequest("invalid Cognito token request");
    } catch (IllegalStateException e) {
      return AuthCallbackExchangeResult.forbidden("Cognito token exchange rejected");
    } catch (RuntimeException e) {
      return AuthCallbackExchangeResult.forbidden("Cognito token exchange failed");
    }

    String sub = null;
    if (!isBlank(tokens.getIdToken())) {
      sub = JwtUtils.getSub(tokens.getIdToken());
    }
    if (isBlank(sub)) {
      sub = JwtUtils.getSubFromAccess(tokens.getAccessToken());
    }
    if (isBlank(sub)) {
      return AuthCallbackExchangeResult.forbidden("authentication subject is missing");
    }

    if (isBlank(tokens.getRefreshToken())) {
      return AuthCallbackExchangeResult.badRequest("refreshToken is missing");
    }

    int refreshTtlSec = parseIntOrDefault(refreshTtlSecStr, DEFAULT_REFRESH_TTL_SEC);

    return AuthCallbackExchangeResult.redirect(
        sub,
        tokens.getRefreshToken(),
        refreshTtlSec,
        redirectAfterLogin,
        cookieDomain);
  }

  @Override
  public RefreshTokenResult refresh(RefreshTokenRequest request) {
    // 1) 요청 검증
    if (request == null) {
      return RefreshTokenResult.badRequest("refresh request is required");
    }
    String refreshToken = trimToNull(request.getRefreshToken());
    if (isBlank(refreshToken)) {
      return RefreshTokenResult.badRequest("refreshToken is required");
    }

    // 2) 필수 환경값 조회
    String domain = trimToNull(env.get(CognitoConstants.COGNITO_DOMAIN));
    String clientId = trimToNull(env.get(CognitoConstants.COGNITO_CLIENT_ID));
    String clientSecret = trimToNull(env.get(CognitoConstants.COGNITO_CLIENT_SECRET));

    List<String> missing = new ArrayList<>();
    if (isBlank(domain)) {
      missing.add(CognitoConstants.COGNITO_DOMAIN);
    }
    if (isBlank(clientId)) {
      missing.add(CognitoConstants.COGNITO_CLIENT_ID);
    }

    if (!missing.isEmpty()) {
      return RefreshTokenResult.badRequest("missing required env: " + String.join(",", missing));
    }

    // 3) Cognito 갱신 endpoint 구성
    String tokenEndpoint = CognitoHttpClients.tokenUri(domain).toString();

    // 4) Cognito 갱신 요청
    final TokenBundle tokens;
    try {
      tokens =
          cognitoTokenClient.refresh(
              CognitoRefreshRequest.of(
                  tokenEndpoint,
                  clientId,
                  clientSecret,
                  refreshToken));
    } catch (RuntimeException e) {
      return RefreshTokenResult.forbidden("Cognito refresh failed");
    }

    // 5) 토큰 결과 검증
    if (isBlank(tokens.getAccessToken())) {
      return RefreshTokenResult.forbidden("accessToken is missing");
    }

    String nextRefreshToken = trimToNull(tokens.getRefreshToken());
    if (isBlank(nextRefreshToken)) {
      nextRefreshToken = refreshToken;
    }

    if (isBlank(tokens.getIdToken())) {
      return RefreshTokenResult.forbidden("idToken is missing");
    }

    // 6) 갱신 결과 반환
    return RefreshTokenResult.success(
        tokens.getIdToken(),
        tokens.getAccessToken(),
        nextRefreshToken,
        tokens.getExpiresInSec(),
        envVars.getCookieDomain());
  }

  @Override
  public LogoutResult logout(LogoutRequest request) {
    // 1) 요청 검증
    if (request == null) {
      return LogoutResult.badRequest("logout request is required");
    }
    String normalizedSessionId = trimToNull(request.getSessionId());
    if (isBlank(normalizedSessionId)) {
      return LogoutResult.badRequest("sessionId is required");
    }
    String refreshToken = trimToNull(request.getRefreshToken());
    if (isBlank(refreshToken)) {
      return LogoutResult.badRequest("refreshToken is required");
    }

    // 2) 필수 환경값 조회
    String domain = trimToNull(env.get(CognitoConstants.COGNITO_DOMAIN));
    String clientId = trimToNull(env.get(CognitoConstants.COGNITO_CLIENT_ID));
    String clientSecret = trimToNull(env.get(CognitoConstants.COGNITO_CLIENT_SECRET));

    String redirectAfterLogout =
        Optional.ofNullable(trimToNull(env.get(CognitoConstants.REDIRECT_AFTER_LOGOUT)))
            .orElse(DEFAULT_REDIRECT_AFTER_LOGOUT);

    String cookieDomain = trimToNull(env.get(CognitoConstants.COOKIE_DOMAIN));

    List<String> missing = new ArrayList<>();
    if (isBlank(domain)) {
      missing.add(CognitoConstants.COGNITO_DOMAIN);
    }
    if (isBlank(clientId)) {
      missing.add(CognitoConstants.COGNITO_CLIENT_ID);
    }

    if (!missing.isEmpty()) {
      return LogoutResult.badRequest("missing required env: " + String.join(",", missing));
    }

    try {
      cognitoTokenClient.revoke(
          CognitoRevokeRequest.of(
              CognitoHttpClients.revokeUri(domain).toString(),
              clientId,
              clientSecret,
              refreshToken));

      return LogoutResult.redirect(
          JwtUtils.getSub(refreshToken),
          refreshToken,
          DEFAULT_REFRESH_TTL_SEC,
          redirectAfterLogout,
          cookieDomain);
    } catch (RuntimeException e) {
      return LogoutResult.forbidden("Cognito revoke failed");
    }
  }

  private static String trimToNull(String v) {
    if (v == null) {
      return null;
    }
    String t = v.trim();
    return t.isEmpty() ? null : t;
  }

  private static boolean isBlank(String v) {
    return v == null || v.isBlank();
  }

  private static int parseIntOrDefault(String v, int def) {
    try {
      return Integer.parseInt(v);
    } catch (NumberFormatException ignore) {
      return def;
    }
  }
}

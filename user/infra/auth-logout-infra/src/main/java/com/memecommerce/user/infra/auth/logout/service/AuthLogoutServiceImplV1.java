package com.memecommerce.user.infra.auth.logout.service;

import com.memecommerce.platform.aws.cognito.CognitoConstants;
import com.memecommerce.platform.aws.cognito.CognitoHttpClients;
import com.memecommerce.user.auth.infra.client.CognitoTokenClientImplV1;
import com.memecommerce.user.auth.infra.env.EnvProvider;
import com.memecommerce.user.auth.infra.usecase.command.CognitoRevokeCommand;
import com.memecommerce.user.port.auth.logout.service.AuthLogoutServiceV1;
import com.memecommerce.user.port.auth.logout.usecase.command.LogoutCommand;
import com.memecommerce.user.port.auth.logout.usecase.result.LogoutResult;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;

// 테스트 3
@RequiredArgsConstructor
public class AuthLogoutServiceImplV1 implements AuthLogoutServiceV1 {
  private final EnvProvider env;
  private final CognitoTokenClientImplV1 cognitoTokenClient;

  @Override
  public LogoutResult logout(LogoutCommand command) {
    // 1) 요청 검증
    if (command == null) {
      return LogoutResult.invalidRequest("logout command is required");
    }
    String normalizedSessionId = trimToNull(command.getSessionId());
    if (isBlank(normalizedSessionId)) {
      return LogoutResult.invalidRequest("sessionId is required");
    }
    String refreshToken = trimToNull(command.getRefreshToken());
    if (isBlank(refreshToken)) {
      return LogoutResult.invalidRequest("refreshToken is required");
    }

    // 2) 필수 환경값 조회
    String domain = trimToNull(env.get(CognitoConstants.COGNITO_DOMAIN));
    String clientId = trimToNull(env.get(CognitoConstants.COGNITO_CLIENT_ID));
    String clientSecret = trimToNull(env.get(CognitoConstants.COGNITO_CLIENT_SECRET));

    String cookieDomain = trimToNull(env.get(CognitoConstants.COOKIE_DOMAIN));

    List<String> missing = new ArrayList<>();
    if (isBlank(domain)) {
      missing.add(CognitoConstants.COGNITO_DOMAIN);
    }
    if (isBlank(clientId)) {
      missing.add(CognitoConstants.COGNITO_CLIENT_ID);
    }

    if (!missing.isEmpty()) {
      return LogoutResult.invalidRequest("missing required env: " + String.join(",", missing));
    }

    try {
      cognitoTokenClient.revoke(
          CognitoRevokeCommand.of(
              CognitoHttpClients.revokeUri(domain).toString(),
              clientId,
              clientSecret,
              refreshToken));

      return LogoutResult.success(cookieDomain);
    } catch (RuntimeException e) {
      return LogoutResult.failed("Cognito revoke failed");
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
}

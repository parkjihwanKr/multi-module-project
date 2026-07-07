package com.memecommerce.user.infra.auth.refresh.service;

import com.memecommerce.platform.aws.cognito.CognitoConstants;
import com.memecommerce.platform.aws.cognito.CognitoHttpClients;
import com.memecommerce.platform.jwt.JwtUtils;
import com.memecommerce.user.auth.infra.client.CognitoTokenClientImplV1;
import com.memecommerce.user.auth.infra.env.EnvProvider;
import com.memecommerce.user.auth.infra.env.EnvVars;
import com.memecommerce.user.auth.infra.usecase.command.CognitoRefreshCommand;
import com.memecommerce.user.auth.infra.usecase.result.TokenBundle;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import com.memecommerce.user.infra.auth.refresh.repository.AuthRefreshRepositoryV1;
import com.memecommerce.user.port.auth.refresh.service.AuthRefreshServiceV1;
import com.memecommerce.user.port.auth.refresh.usecase.command.RefreshTokenCommand;
import com.memecommerce.user.port.auth.refresh.usecase.result.RefreshTokenResult;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class AuthRefreshServiceImplV1 implements AuthRefreshServiceV1 {

  private final EnvProvider env;
  private final EnvVars envVars;
  private final CognitoTokenClientImplV1 cognitoTokenClient;
  private final AuthRefreshRepositoryV1 refreshRepository;

  @Override
  public RefreshTokenResult refresh(RefreshTokenCommand command) {
    // 1) 요청 검증
    if (command == null) {
      return RefreshTokenResult.invalidRequest("refresh command is required");
    }
    String refreshToken = trimToNull(command.getRefreshToken());
    if (isBlank(refreshToken)) {
      return RefreshTokenResult.invalidRequest("refreshToken is required");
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
      return RefreshTokenResult.invalidRequest("missing required env: " + String.join(",", missing));
    }

    // 3) Cognito 갱신 endpoint 구성
    String tokenEndpoint = CognitoHttpClients.tokenUri(domain).toString();

    // 4) Cognito 갱신 요청
    final TokenBundle tokens;
    try {
      tokens =
          cognitoTokenClient.refresh(
              CognitoRefreshCommand.of(
                  tokenEndpoint,
                  clientId,
                  clientSecret,
                  refreshToken));
    } catch (RuntimeException e) {
      return RefreshTokenResult.failed("Cognito refresh failed");
    }

    // 5) 토큰 결과 검증
    if (isBlank(tokens.getAccessToken())) {
      return RefreshTokenResult.rejected("accessToken is missing");
    }

    String nextRefreshToken = trimToNull(tokens.getRefreshToken());
    if (isBlank(nextRefreshToken)) {
      nextRefreshToken = refreshToken;
    }

    if (isBlank(tokens.getIdToken())) {
      return RefreshTokenResult.rejected("idToken is missing");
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
  public String extractSub(String token) {
    if (token == null || token.isBlank()) return null;
    return JwtUtils.getSub(token);
  }

  @Override
  public User findBySub(String newTokenSub) {
    return refreshRepository.findBySub(newTokenSub).orElseThrow(
        ()-> new UserCustomException(UserExceptionCode.NOT_FOUND));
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

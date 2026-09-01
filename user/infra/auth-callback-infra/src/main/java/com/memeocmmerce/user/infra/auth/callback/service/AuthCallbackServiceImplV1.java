package com.memeocmmerce.user.infra.auth.callback.service;

import com.memecommerce.platform.aws.cognito.CognitoConstants;
import com.memecommerce.platform.aws.cognito.CognitoHttpClients;
import com.memecommerce.platform.jwt.JwtUtils;
import com.memecommerce.user.auth.infra.client.CognitoTokenClientImplV1;
import com.memecommerce.user.auth.infra.env.EnvProvider;
import com.memecommerce.user.auth.infra.usecase.command.CognitoTokenCommand;
import com.memecommerce.user.auth.infra.usecase.result.TokenBundle;
import com.memecommerce.user.domain.entity.Gender;
import com.memecommerce.user.domain.entity.Role;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.port.auth.callback.service.AuthCallbackServiceV1;
import com.memecommerce.user.port.auth.callback.usecase.command.AuthCallbackCommand;
import com.memecommerce.user.port.auth.callback.usecase.result.AuthCallbackExchangeResult;
import com.memeocmmerce.user.infra.auth.callback.repository.AuthCallbackRepositoryV1;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

@Slf4j
@RequiredArgsConstructor
public class AuthCallbackServiceImplV1 implements AuthCallbackServiceV1 {

  private static final int DEFAULT_REFRESH_TTL_SEC = 604800;
  private static final String DEFAULT_REDIRECT_AFTER_LOGIN = "https://memeowhub.com/";
  private static final String DEFAULT_PROVIDER_NAME = "KAKAO";
  private static final String DEFAULT_DISPLAY_NAME = "User";
  private static final SecureRandom RANDOM = new SecureRandom();
  private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();

  private final EnvProvider env;
  private final AuthCallbackRepositoryV1 authCallbackRepository;
  private final CognitoTokenClientImplV1 cognitoTokenClient;
  private final Clock clock;

  @Override
  public User ensureUserExists(AuthCallbackExchangeResult result) {
    String sub = result.getSub();
    Optional<User> existingUser = authCallbackRepository.findBySub(sub);
    if (existingUser.isPresent()) {
      return existingUser.get();
    }

    Instant now = Instant.now(clock);
    User user = User.builder()
        .id(UUID.randomUUID().toString())
        .sub(sub)
        .email(trimToNull(result.getEmail()))
        .provider(DEFAULT_PROVIDER_NAME)
        .nickname(defaultDisplayName(result))
        .name(defaultDisplayName(result))
        .gender(Gender.OTHER)
        .pubId(generatePubId())
        .role(Role.USER)
        .createdAt(now)
        .updatedAt(now)
        .lastLoginAt(now)
        .build();

    try {
      authCallbackRepository.create(user, now);
      return user;
    } catch (ConditionalCheckFailedException ignored) {
      log.info("AuthCallback user already created by another request. sub={}", sub);
      return authCallbackRepository.findBySub(sub)
          .orElseThrow(() -> new IllegalStateException("created user is missing"));
    }
  }

  @Override
  public AuthCallbackExchangeResult callbackHostedUi(AuthCallbackCommand command){
    Map<String, String> qp = Optional.ofNullable(command.getQueryParams()).orElse(Map.of());

    String err = trimToNull(qp.get("error"));
    if (err != null) {
      String desc = Optional.ofNullable(trimToNull(qp.get("error_description"))).orElse(err);
      return AuthCallbackExchangeResult.rejected("Cognito callback error: " + desc);
    }

    String code = trimToNull(qp.get("code"));
    if (isBlank(code)) {
      return AuthCallbackExchangeResult.invalidRequest("code is required");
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
      return AuthCallbackExchangeResult.invalidRequest(
          "missing required env: " + String.join(",", missing));
    }

    String tokenEndpoint = CognitoHttpClients.tokenUri(domain).toString();

    final TokenBundle tokens;
    long tokenStartedAt = System.nanoTime();
    try {
      tokens =
          cognitoTokenClient.exchangeAuthCode(
              CognitoTokenCommand.of(tokenEndpoint, clientId, clientSecret, redirectUri, code));
    } catch (IllegalArgumentException e) {
      return AuthCallbackExchangeResult.invalidRequest("invalid Cognito token command");
    } catch (IllegalStateException e) {
      log.warn("Cognito token exchange rejected: {}", e.getMessage());
      return AuthCallbackExchangeResult.rejected("Cognito token exchange rejected");
    } catch (RuntimeException e) {
      log.error("Cognito token exchange failed", e);
      return AuthCallbackExchangeResult.failed("Cognito token exchange failed");
    } finally {
      logElapsed("cognito-token-exchange", tokenStartedAt);
    }

    String sub = null;
    if (!isBlank(tokens.getIdToken())) {
      sub = JwtUtils.getSub(tokens.getIdToken());
    }
    if (isBlank(sub)) {
      sub = JwtUtils.getSubFromAccess(tokens.getAccessToken());
    }
    if (isBlank(sub)) {
      return AuthCallbackExchangeResult.rejected("authentication subject is missing");
    }

    if (isBlank(tokens.getRefreshToken())) {
      return AuthCallbackExchangeResult.invalidRequest("refreshToken is missing");
    }

    String email = JwtUtils.getEmail(tokens.getIdToken()).orElse(null);
    String name =
        firstText(
            JwtUtils.getClaim(tokens.getIdToken(), "name", String.class).orElse(null),
            JwtUtils.getClaim(tokens.getIdToken(), "nickname", String.class).orElse(null));

    int refreshTtlSec = parseIntOrDefault(refreshTtlSecStr, DEFAULT_REFRESH_TTL_SEC);

    return AuthCallbackExchangeResult.success(
        sub,
        email,
        name,
        tokens.getRefreshToken(),
        refreshTtlSec,
        redirectAfterLogin,
        cookieDomain);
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

  private static String firstText(String... values) {
    if (values == null) {
      return null;
    }
    for (String value : values) {
      String normalized = trimToNull(value);
      if (normalized != null) {
        return normalized;
      }
    }
    return null;
  }

  private static String defaultDisplayName(AuthCallbackExchangeResult result) {
    String name = firstText(result.getName(), emailLocalPart(result.getEmail()));
    return name == null ? DEFAULT_DISPLAY_NAME : name;
  }

  private static String emailLocalPart(String email) {
    String normalized = trimToNull(email);
    if (normalized == null) {
      return null;
    }
    int at = normalized.indexOf('@');
    return at <= 0 ? normalized : normalized.substring(0, at);
  }

  private static String generatePubId() {
    byte[] buf = new byte[10];
    RANDOM.nextBytes(buf);
    return "ns-" + B64.encodeToString(buf);
  }

  private static void logElapsed(String step, long startedAt) {
    log.info(
        "AuthCallback elapsed. step={}, elapsedMs={}",
        step,
        TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt));
  }
}

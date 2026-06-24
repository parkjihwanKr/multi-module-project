package com.memecommerce.user.auth.infra.env;

import com.memecommerce.user.auth.infra.constants.AuthConstants;
import java.util.Optional;

public final class EnvVarsLoader {

  public EnvVars load(EnvProvider env) {
    String domain = trimToNull(env.get(AuthConstants.COGNITO_DOMAIN));
    String clientId = trimToNull(env.get(AuthConstants.COGNITO_CLIENT_ID));
    String clientSecret = trimToNull(env.get(AuthConstants.COGNITO_CLIENT_SECRET)); // 선택값
    String redirectUri = trimToNull(env.get(AuthConstants.REDIRECT_URI));
    String cookieDomain = trimToNull(env.get(AuthConstants.COOKIE_DOMAIN)); // 선택값

    String redirectAfterLogin = Optional.ofNullable(trimToNull(env.get(AuthConstants.REDIRECT_AFTER_LOGIN)))
        .filter(s -> !s.isBlank())
        .orElse("https://prod.memeowhub.com/");

    String refreshTtlSecStr = Optional.ofNullable(trimToNull(env.get(AuthConstants.REFRESH_TTL_SEC)))
        .orElse(AuthConstants.DEFAULT_REFRESH_TTL_SEC);

    String tokenEndpoint = (domain == null) ? null : "https://" + domain + AuthConstants.OAUTH2_TOKEN_URL;

    return EnvVars.of(
        domain, clientId, clientSecret,
        redirectUri, redirectAfterLogin, cookieDomain,
        refreshTtlSecStr, tokenEndpoint);
  }

  private static String trimToNull(String v) {
    if (v == null) return null;
    String t = v.trim();
    return t.isEmpty() ? null : t;
  }
}

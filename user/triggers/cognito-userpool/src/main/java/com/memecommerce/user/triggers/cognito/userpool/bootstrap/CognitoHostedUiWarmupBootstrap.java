package com.memecommerce.user.triggers.cognito.userpool.bootstrap;

import com.memecommerce.common.warmup.core.WarmupCore;
import com.memecommerce.common.warmup.http.WarmupHttp;
import com.memecommerce.user.triggers.cognito.userpool.constants.CognitoUserPoolConstants;
import java.net.URI;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public final class CognitoHostedUiWarmupBootstrap {

  private static final AtomicBoolean WARMED = new AtomicBoolean(false);

  private static final String COGNITO_ISSUER =
      System.getenv().get(CognitoUserPoolConstants.Env.COGNITO_ISSUER);

  private static final String COGNITO_DOMAIN =
      System.getenv().get(CognitoUserPoolConstants.Env.COGNITO_DOMAIN);

  private static final String TOKEN_URL =
      System.getenv().get(CognitoUserPoolConstants.Env.TOKEN_URL);

  private static final String WARMUP_TOUCH_URL =
      System.getenv().getOrDefault(
          CognitoUserPoolConstants.Env.WARMUP_TOUCH_URL,
          CognitoUserPoolConstants.Env.DEFAULT_WARMUP_TOUCH_URL);

  private CognitoHostedUiWarmupBootstrap() {}

  /**
   * Lambda cold start 시점에만 호출되도록 Handler static 블록에서 호출하는 용도.
   * warmup 실패는 기능 장애가 아니므로 예외는 삼킨다.
   */
  public static void warmupIfNeeded() {
    if (WARMED.get()) return;
    synchronized (CognitoHostedUiWarmupBootstrap.class) {
      if (WARMED.get()) return;

      try {
        WarmupCore.base();

        // (1) OIDC discovery
        if (COGNITO_ISSUER != null && !COGNITO_ISSUER.isBlank()) {
          String base = COGNITO_ISSUER.endsWith("/") ? COGNITO_ISSUER : COGNITO_ISSUER + "/";
          WarmupHttp.touch(URI.create(base + ".well-known/openid-configuration"));
        }

        // (2) JWKS (Hosted UI 커스텀 도메인 기준)
        if (COGNITO_DOMAIN != null && !COGNITO_DOMAIN.isBlank()) {
          String dom = COGNITO_DOMAIN.endsWith("/")
              ? COGNITO_DOMAIN.substring(0, COGNITO_DOMAIN.length() - 1)
              : COGNITO_DOMAIN;
          WarmupHttp.touch(URI.create(dom + "/oauth2/jwks"));
        }

        // (3) Token endpoint
        if (TOKEN_URL != null && !TOKEN_URL.isBlank()) {
          WarmupHttp.touch(URI.create(TOKEN_URL));
        }

        // (4) 커스텀 터치
        if (WARMUP_TOUCH_URL != null && !WARMUP_TOUCH_URL.isBlank()) {
          WarmupHttp.touch(URI.create(WARMUP_TOUCH_URL));
        }

        WARMED.set(true);
        log.info("[CognitoWarmup] http warmup OK");
      } catch (Throwable t) {
        // 장애가 아니라 최적화이므로 debug 정도로만
        log.debug("[CognitoWarmup] http warmup skipped: {}", t.toString());
      }
    }
  }
}
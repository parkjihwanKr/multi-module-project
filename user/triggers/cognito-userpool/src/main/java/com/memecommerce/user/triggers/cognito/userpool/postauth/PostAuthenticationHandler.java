package com.memecommerce.user.triggers.cognito.userpool.postauth;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.CognitoUserPoolPostAuthenticationEvent;
import com.memecommerce.common.warmup.core.WarmupCore;
import com.memecommerce.common.warmup.ddb.WarmupDdb;
import com.memecommerce.common.warmup.http.WarmupHttp;
import com.memecommerce.user.port.service.UserServiceV1;
import com.memecommerce.user.triggers.cognito.userpool.constants.CognitoUserPoolConstants;
import com.memecommerce.user.wiring.UserWiring;
import java.net.URI;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class PostAuthenticationHandler
    implements RequestHandler<CognitoUserPoolPostAuthenticationEvent, CognitoUserPoolPostAuthenticationEvent> {

  private static final String REGION =
      System.getenv().getOrDefault(
          CognitoUserPoolConstants.Env.AWS_REGION,
          CognitoUserPoolConstants.Env.DEFAULT_REGION);

  private static final String USER_TABLE =
      System.getenv().getOrDefault(
          CognitoUserPoolConstants.Env.USER_TABLE,
          CognitoUserPoolConstants.Env.DEFAULT_USER_TABLE);

  private static final String SESS_TABLE =
      System.getenv().getOrDefault(
          CognitoUserPoolConstants.Env.SESSIONS_TABLE,
          CognitoUserPoolConstants.Env.DEFAULT_SESSIONS_TABLE);

  // e.g. https://cognito-idp.ap-northeast-2.amazonaws.com/ap-northeast-2_xxx
  private static final String COGNITO_ISSUER =
      System.getenv().get(CognitoUserPoolConstants.Env.COGNITO_ISSUER);

  // e.g. https://auth.dev.baegobiseu.com
  private static final String COGNITO_DOMAIN =
      System.getenv().get(CognitoUserPoolConstants.Env.COGNITO_DOMAIN);

  // e.g. https://<domain>/oauth2/token
  private static final String TOKEN_URL =
      System.getenv().get(CognitoUserPoolConstants.Env.TOKEN_URL);

  private static final String WARM_TOUCH =
      System.getenv().getOrDefault(
          CognitoUserPoolConstants.Env.WARMUP_TOUCH_URL,
          CognitoUserPoolConstants.Env.DEFAULT_WARMUP_TOUCH_URL);

  // NOTE: 기존 로직 유지 (UserWiring 직접 사용)
  private static final UserServiceV1 userService = UserWiring.userService();

  static {
    try {
      // 0) JIT 등에 건드려서 JVM 기본 유틸 예열
      WarmupCore.base(); // 아주 가볍고 안전

      // 1) OIDC/JWKS/토큰 엔드포인트 비동기 터치(비차단)
      URI oidcCfg = (COGNITO_ISSUER != null)
          ? URI.create(COGNITO_ISSUER.endsWith("/")
          ? COGNITO_ISSUER + ".well-known/openid-configuration"
          : COGNITO_ISSUER + "/.well-known/openid-configuration")
          : null;

      if (oidcCfg != null) WarmupHttp.touch(oidcCfg);

      if (COGNITO_DOMAIN != null && !COGNITO_DOMAIN.isBlank()) {
        String base = COGNITO_DOMAIN.endsWith("/")
            ? COGNITO_DOMAIN.substring(0, COGNITO_DOMAIN.length() - 1)
            : COGNITO_DOMAIN;
        WarmupHttp.touch(URI.create(base + "/oauth2/jwks"));
      }

      if (TOKEN_URL != null && !TOKEN_URL.isBlank()) {
        WarmupHttp.touch(URI.create(TOKEN_URL));
      }

      if (!WARM_TOUCH.isBlank()) {
        WarmupHttp.touch(URI.create(WARM_TOUCH));
      }

      // 2) DDB 경로 예열
      var region = software.amazon.awssdk.regions.Region.of(REGION);
      var ddb = WarmupDdb.newClient(region);

      WarmupDdb.warmup(ddb, USER_TABLE, CognitoUserPoolConstants.Attr.SUB);
      WarmupDdb.warmup(ddb, SESS_TABLE, "userSub"); // 세션 PK는 상수화 안 함(원본 유지)

    } catch (Throwable t) {
      log.info("warmup skipped: {}", t.getMessage());
    }
  }

  @Override
  public CognitoUserPoolPostAuthenticationEvent handleRequest(
      CognitoUserPoolPostAuthenticationEvent event, Context context) {
    log.info("Post Authentication handler start...");
    long entire_t0 = System.nanoTime();

    var attrs = event.getRequest().getUserAttributes();
    String sub = attrs.get(CognitoUserPoolConstants.Attr.SUB);

    try {
      log.info("userAttributes : {}", attrs);
      userService.touchLastLogin(sub);

      log.info("[PostAuth] ok requestId={} sub={}", context.getAwsRequestId(), sub);
    } catch (Exception e) {
      log.error("[PostAuth] error requestId={}, msg={}, sub={}",
          context.getAwsRequestId(), e.getMessage(), sub);
    }

    long entire_t1 = System.nanoTime();
    log.info("[PostAuth] entire time : {}", (entire_t1 - entire_t0) / 1_000_000);
    return event;
  }
}
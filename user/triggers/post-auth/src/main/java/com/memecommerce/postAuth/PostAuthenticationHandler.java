package com.memecommerce.postAuth;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.CognitoUserPoolPostAuthenticationEvent;
import com.memecommerce.common.warmup.core.WarmupCore;
import com.memecommerce.common.warmup.ddb.WarmupDdb;
import com.memecommerce.common.warmup.http.WarmupHttp;
import com.memecommerce.platform.adapters.lambda.user.UserPorts;
import com.memecommerce.user.infra.factory.UserServiceFactory;
import com.memecommerce.user.port.service.UserServiceV1;
import java.net.URI;
import lombok.extern.slf4j.Slf4j;

// error fix
@Slf4j
public class PostAuthenticationHandler
    implements RequestHandler<CognitoUserPoolPostAuthenticationEvent, CognitoUserPoolPostAuthenticationEvent> {

  private static final String REGION
      = System.getenv().getOrDefault(
          "AWS_REGION", "ap-northeast-2");
  private static final String USER_TABLE
      = System.getenv().getOrDefault(
          "USER_TABLE", "memecommerce-users");
  private static final String SESS_TABLE
      = System.getenv().getOrDefault(
          "SESSIONS_TABLE", "memecommerce-sessions");
  // e.g. https://cognito-idp.ap-northeast-2.amazonaws.com/ap-northeast-2_xxx
  private static final String COGNITO_ISSUER
      = System.getenv().get("COGNITO_ISSUER");
  // e.g. https://auth.dev.baegobiseu.com
  private static final String COGNITO_DOMAIN
      = System.getenv().get("COGNITO_DOMAIN");
  // e.g. https://<domain>/oauth2/token
  private static final String TOKEN_URL
      = System.getenv().get("TOKEN_URL");
  private static final String WARM_TOUCH
      = System.getenv().getOrDefault("WARMUP_TOUCH_URL", "");
  // 테스트
  private static final UserServiceV1 userService = UserPorts.userService();
  static {
    try {
      // 0) JIT 등에 건드려서 JVM 기본 유틸 예열
      WarmupCore.base(); // 아주 가볍고 안전 :contentReference[oaicite:4]{index=4}

      // 1) OIDC/JWKS/토큰 엔드포인트 비동기 터치(비차단)
      //    - Issuer → /.well-known/openid-configuration
      //    - JWKS    → /oauth2/jwks (Hosted UI 도메인 기준)
      //    - Token   → TOKEN_URL
      URI oidcCfg = (COGNITO_ISSUER != null)
          ? URI.create(COGNITO_ISSUER.endsWith("/")
          ? COGNITO_ISSUER + ".well-known/openid-configuration"
          : COGNITO_ISSUER + "/.well-known/openid-configuration")
          : null;
      if (oidcCfg != null) WarmupHttp.touch(oidcCfg);     // 400ms 요청, 800ms 전체 제한 :contentReference[oaicite:5]{index=5}

      if (COGNITO_DOMAIN != null && !COGNITO_DOMAIN.isBlank()) {
        String base = COGNITO_DOMAIN.endsWith("/") ? COGNITO_DOMAIN
            .substring(0, COGNITO_DOMAIN.length()-1) : COGNITO_DOMAIN;
        WarmupHttp.touch(URI.create(base + "/oauth2/jwks")); // JWKS touch :contentReference[oaicite:6]{index=6}
      }
      if (TOKEN_URL != null && !TOKEN_URL.isBlank()) {
        WarmupHttp.touch(URI.create(TOKEN_URL)); // Token endpoint touch :contentReference[oaicite:7]{index=7}
      }
      if (!WARM_TOUCH.isBlank()) {
        WarmupHttp.touch(URI.create(WARM_TOUCH)); // 필요시 커스텀 터치(옵션) :contentReference[oaicite:8]{index=8}
      }

      // 2) DDB 경로 예열: describeTable 실패 시 key 읽기
      var region = software.amazon.awssdk.regions.Region.of(REGION);
      var ddb = WarmupDdb.newClient(region);
      WarmupDdb.warmup(ddb, USER_TABLE, "sub");
      WarmupDdb.warmup(ddb, SESS_TABLE, "userSub");

    } catch (Throwable t) {
      log.info("warmup skipped: {}" + t.getMessage());
    }
  }

  @Override
  public CognitoUserPoolPostAuthenticationEvent handleRequest(
      CognitoUserPoolPostAuthenticationEvent event, Context context) {
    log.info("Post Authentication handler start...");
    long entire_t0 = System.nanoTime();

    // 비동기로 처리하는게 좋을듯?
    var attrs = event.getRequest().getUserAttributes();
    String sub = attrs.get("sub");

    try {
      log.info("userAttributes : {}", attrs);
      userService.touchLastLogin(sub);

      log.info(
          "[PostAuth] ok requestId=" + context.getAwsRequestId()+ " sub : " + sub);
    } catch (Exception e) {
      log.error(
          "[PostAuth] error requestId= {}, msg = {}, error sub = {}"
          ,context.getAwsRequestId(),e.getMessage(), sub);
    }
    // 반드시 원본 이벤트 반환하여 Cognito 플로우 계속
    long entire_t1 = System.nanoTime();
    log.info(
        "[PostAuth] entire time : "+(entire_t1 - entire_t0) / 1_000_000);
    return event;
  }
}

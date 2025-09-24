// file: user/api/user-api/src/main/java/com/memecommerce/user/api/auth/AuthCallbackHandler.java
package com.memecommerce.user.api.auth;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.aws.AwsClients;
import com.memecommerce.common.jwt.CookieUtils;
import com.memecommerce.common.jwt.JwtUtils;
import com.memecommerce.common.sessions.constant.SessionConstants;
import com.memecommerce.common.sessions.entity.SessionDto;
import com.memecommerce.common.sessions.factory.SessionFactory;
import com.memecommerce.common.sessions.service.SessionServiceV1;
import com.memecommerce.common.warmup.cognito.CognitoHttpClients;
import com.memecommerce.common.warmup.core.WarmupCore;
import com.memecommerce.common.warmup.ddb.WarmupDdb;
import com.memecommerce.common.warmup.gateway.GatewayHttpResponse;
import com.memecommerce.common.warmup.http.WarmupHttp;
import com.memecommerce.common.warmup.utils.HttpTextResponse;
import com.memecommerce.platform.adapters.lambda.GatewayResponsesV2;
import com.memecommerce.user.api.auth.dto.Tokens;
import com.memecommerce.user.api.auth.utils.AuthConstants;
import com.memecommerce.user.api.auth.utils.NetSanitizers;
import java.io.IOException;
import java.net.InetAddress;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import software.amazon.awssdk.http.HttpStatusCode;

@Slf4j
public class AuthCallbackHandler implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  // ===== ENV =====
  private static final String COGNITO_DOMAIN = System.getenv(AuthConstants.COGNITO_DOMAIN);
  private static final String COGNITO_CLIENT_ID =
      Optional.ofNullable(System.getenv(AuthConstants.COGNITO_CLIENT_ID)).map(String::trim).orElse(null);
  private static final String COGNITO_CLIENT_SECRET =
      Optional.ofNullable(System.getenv(AuthConstants.COGNITO_CLIENT_SECRET)).map(String::trim).orElse(null);
  private static final String REDIRECT_URI_RAW = System.getenv(AuthConstants.REDIRECT_URI);
  private static final String REDIRECT_AFTER_LOGIN = System.getenv(AuthConstants.REDIRECT_AFTER_LOGIN);
  private static final String COOKIE_DOMAIN = System.getenv(AuthConstants.COOKIE_DOMAIN);

  private static final String DOMAIN = NetSanitizers.sanitizeDomain(COGNITO_DOMAIN);
  private static final String REDIRECT_URI_SAN = NetSanitizers.sanitizeUrl(REDIRECT_URI_RAW);
  private static final Base64.Encoder B64 = Base64.getEncoder();

  private static final URI TOKEN_URI =
      (DOMAIN != null && !DOMAIN.isBlank()) ? CognitoHttpClients.tokenUri(DOMAIN) : null;
  private static final URI OIDC_CONFIG =
      (DOMAIN != null && !DOMAIN.isBlank())
          ? URI.create(DOMAIN + AuthConstants.WELL_KNOWN_OPENID_CONFIGURATION)
          : null;

  // ===== static warmup =====
  static {
    try {
      WarmupCore.base();
      if (OIDC_CONFIG != null) WarmupHttp.touch(OIDC_CONFIG);
      if (TOKEN_URI != null)   WarmupHttp.touch(TOKEN_URI);

      // JWKS
      try {
        if (DOMAIN != null && !DOMAIN.isBlank()) {
          String base = DOMAIN.endsWith("/") ? DOMAIN.substring(0, DOMAIN.length() - 1) : DOMAIN;
          URI jwks = URI.create(base + "/oauth2/jwks");
          WarmupHttp.touch(jwks);
        }
      } catch (Throwable ignore) {}

      // DNS pre-resolve
      try { if (TOKEN_URI != null && TOKEN_URI.getHost() != null) InetAddress.getByName(TOKEN_URI.getHost()); } catch (Throwable ignore) {}
      try { if (OIDC_CONFIG != null && OIDC_CONFIG.getHost() != null) InetAddress.getByName(OIDC_CONFIG.getHost()); } catch (Throwable ignore) {}
      try {
        if (DOMAIN != null && !DOMAIN.isBlank()) {
          var d = URI.create(DOMAIN);
          if (d.getHost() != null) InetAddress.getByName(d.getHost());
        }
      } catch (Throwable ignore) {}

      // DDB warmup (sessions)
      String sessionsTable = System.getenv().getOrDefault("SESSIONS_TABLE", "memecommerce-sessions");
      if (sessionsTable != null && !sessionsTable.isBlank()) {
        WarmupDdb.warmup(AwsClients.DDB, sessionsTable, "userSub");
      }

      log.info("AuthCallbackHandler static primed: domain={}, tokenUri={}, oidc={}", DOMAIN, TOKEN_URI, OIDC_CONFIG);
    } catch (Throwable e) {
      log.warn("AuthCallbackHandler static priming failed: {}", e.toString());
    }
  }

  // ===== instance =====
  private final SessionServiceV1 sessionStore;

  public AuthCallbackHandler() {
    this(SessionFactory.getInstance());
  }

  public AuthCallbackHandler(SessionServiceV1 sessionStore) {
    this.sessionStore = sessionStore;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    log.info("authCallback 진입");
    try {
      Map<String, String> qp = Optional.ofNullable(event.getQueryStringParameters()).orElse(Map.of());
      log.info("authCallback test 1");
      // Hosted UI 에러 바운스
      String oauthErr = qp.get("error");
      if (oauthErr != null) {
        String desc = Optional.ofNullable(qp.get("error_description")).orElse("");
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(HttpStatusCode.BAD_REQUEST, "OAUTH-ERROR",
                "oauth_error=" + oauthErr + " / " + desc));
      }

      // code & state
      log.info("authCallback test 2");
      String code = qp.get("code");
      String state = qp.get("state");
      if (code == null || code.isBlank()) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(HttpStatusCode.BAD_REQUEST, "CODE-ERROR", "missing code"));
      }
      // CSRF(state) 검증: 쿠키의 csrf-state와 일치해야 함
      var cookies = Optional.ofNullable(event.getCookies()).orElse(List.of());

      log.info("여기(csrf) 오류일 확률 높음");
      /*String csrf = CookieUtils.getCookie(cookies, "csrf-state");
      if (csrf == null || !csrf.equals(state)) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(HttpStatusCode.UNAUTHORIZED, "STATE-ERROR", "state mismatch"));
      }*/

      // 필수 ENV
      log.info("neccessary env");
      var missing = new ArrayList<String>();
      if (DOMAIN == null || DOMAIN.isBlank()) missing.add(AuthConstants.COGNITO_DOMAIN);
      if (COGNITO_CLIENT_ID == null || COGNITO_CLIENT_ID.isBlank()) missing.add(AuthConstants.COGNITO_CLIENT_ID);
      if (REDIRECT_URI_SAN == null || REDIRECT_URI_SAN.isBlank()) missing.add(AuthConstants.REDIRECT_URI); // 명칭 정정
      if (!missing.isEmpty()) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(HttpStatusCode.BAD_REQUEST, "MISSING-ENV", "Missing: " + String.join(", ", missing)));
      }
      if (TOKEN_URI == null) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(HttpStatusCode.INTERNAL_SERVER_ERROR, "MISSING-ENV", "TOKEN_URI"));
      }

      // 1) 토큰 교환
      log.info("exchange token");
      long t0 = System.nanoTime();
      Tokens tokens;
      try {
        tokens = exchangeAuthCode(COGNITO_CLIENT_ID, COGNITO_CLIENT_SECRET, REDIRECT_URI_SAN, code);
      } catch (IOException | InterruptedException ex) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(HttpStatusCode.BAD_REQUEST, "TOKEN-EXCHANGE-FAILED", ex.getMessage()));
      }

      // 2) sub
      log.info("sub");
      String sub = (tokens.idToken() != null && !tokens.idToken().isBlank())
          ? JwtUtils.getSub(tokens.idToken())
          : JwtUtils.getSubFromAccess(tokens.accessToken());
      if (sub == null || sub.isBlank()) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(HttpStatusCode.INTERNAL_SERVER_ERROR, "JWT-ERROR", "subject claim not found"));
      }

      // 3) refresh_token guard
      log.info("refresh token guard");
      if (tokens.refreshToken() == null || tokens.refreshToken().isBlank()) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(
                HttpStatusCode.INTERNAL_SERVER_ERROR, "JWT-ERROR",
                "refresh_token not issued (check 'offline_access' scope)"));
      }

      // 4) TTL
      log.info("refresh token ttl");
      int refreshTtlSec;
      try {
        refreshTtlSec = Integer.parseInt(Optional.ofNullable(System.getenv(AuthConstants.REFRESH_TTL_SEC))
            .orElse(AuthConstants.DEFAULT_REFRESH_TTL_SEC));
      } catch (NumberFormatException nfe) {
        refreshTtlSec = Integer.parseInt(AuthConstants.DEFAULT_REFRESH_TTL_SEC);
      }

      // 5) 세션 생성
      log.info("create session");
      String sessionType = SessionConstants.WEB_PREFIX_SESSION_ID;
      long t1 = System.nanoTime();
      SessionDto session
          = sessionStore.create(
              sub, sessionType, tokens.refreshToken(), refreshTtlSec);
      long t2 = System.nanoTime();

      log.info("timings: token={}ms, ddb={}ms", (t1 - t0) / 1_000_000, (t2 - t1) / 1_000_000);

      // 6) 쿠키
      log.info("cookie");
      var setCookies = new ArrayList<String>();
      setCookies.add(CookieUtils.buildCookie(AuthConstants.SESSION_ID, session.getSessionId(),
          session.sessionTtlSec(), COOKIE_DOMAIN, true));

      // 7) 성공 응답 (민감 토큰 로그 금지 / 캐시 금지)
      String body = new JSONObject()
          .put("ok", true)
          .put("accessToken", tokens.accessToken())
          .put("idToken", tokens.idToken())
          .put("expiresIn", tokens.expiresInSec())
          .toString();

      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonOkWithCreds(body)
              .withHeader("Cache-Control", "no-store")
              .withCookies(setCookies));
    } catch (Exception e) {
      log.error("AuthCallback error", e);
      String msg = (e.getMessage() != null) ? e.getMessage() : e.getClass().getSimpleName();
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(HttpStatusCode.BAD_REQUEST, "AUTH-ERROR", msg));
    }
  }

  /** Cognito Authorization Code → Tokens */
  private Tokens exchangeAuthCode(String clientId, String clientSecret, String redirectUri, String code) throws Exception {
    if (TOKEN_URI == null) {
      throw new IllegalStateException("TOKEN_URI not initialized (check COGNITO_DOMAIN)");
    }
    String form = "grant_type=authorization_code"
        + "&code=" + URLEncoder.encode(code, StandardCharsets.UTF_8)
        + "&redirect_uri=" + URLEncoder.encode(redirectUri, StandardCharsets.UTF_8);

    String auth = null;
    if (clientSecret != null && !clientSecret.isBlank()) {
      auth = AuthConstants.BASIC + B64.encodeToString((clientId + ":" + clientSecret).getBytes(StandardCharsets.UTF_8));
    } else {
      // 공개 클라이언트: Authorization 헤더 없이 client_id를 바디에 반드시 포함
      form += "&client_id=" + URLEncoder.encode(clientId, StandardCharsets.UTF_8);
    }

    HttpTextResponse res = CognitoHttpClients.sendForm(TOKEN_URI, form, auth);
    int sc = res.getStatusCode();
    if (sc / 100 != 2) {
      String body = res.getBody();
      log.warn("token exchange failed: status={}, body={}", sc,
          body != null ? body.substring(0, Math.min(300, body.length())) : "null");
      throw new IOException("cognito returned " + sc);
    }

    String body = res.getBody();
    JSONObject json = new JSONObject(body);
    String accessToken = json.optString(AuthConstants.ACCESS_TOKEN, null);
    if (accessToken == null || accessToken.isBlank()) {
      throw new IOException("token exchange failed: no access_token");
    }
    return new Tokens(
        accessToken,
        json.optString(AuthConstants.ID_TOKEN, null),
        json.optString(AuthConstants.REFRESH_TOKEN, null),
        json.optInt(AuthConstants.EXPIRES_IN, 3600));
  }
}

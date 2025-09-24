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

  /**
   * Cognito domain은 custom domain으로 사용하지 말 것 -> 전파 시간에 따라 0.3s~0.6s 지연 가능성
   * COGNITO_DOMAIN : https://dev.auth.ap-northeast-2.amazoncognito.com
   * COGNITO_CLIENT_ID : masking info
   * COGNITO_CLIENT_SECRET : masking info
   * REDIRECT_URI_RAW :https://api.dev.baegobiseu.com/v1/auth/callback
   * REDIRECT_AFTER_LOGIN : https://dev.baegobiseu.com
   * COOKIE_DOMAIN : .dev.baegobiseu.com
   * DOMAIN : https://dev.auth.ap-northeast-2.amazoncognito.com
   * REDIRECT_URI_SAN : https://api.dev.baegobiseu.com/v1/auth/callback
   * TOKEN_URI : https://dev.auth.ap-northeast-2.amazoncognito.com/oauth2/token
   * OIDC_CONFIG : https://dev.auth.ap-northeast-2.amazoncognito.com/.well-known/openid-configuration
   * */
  private static final String COGNITO_DOMAIN
      = System.getenv(AuthConstants.COGNITO_DOMAIN);
  private static final String COGNITO_CLIENT_ID
      = Optional.ofNullable(System.getenv(AuthConstants.COGNITO_CLIENT_ID))
      .map(String::trim).orElse(null);
  private static final String COGNITO_CLIENT_SECRET
      = Optional.ofNullable(System.getenv(
          AuthConstants.COGNITO_CLIENT_SECRET)).map(String::trim).orElse(null);
  private static final String REDIRECT_URI_RAW
      = System.getenv(AuthConstants.REDIRECT_URI);
  private static final String REDIRECT_AFTER_LOGIN
      = System.getenv(AuthConstants.REDIRECT_AFTER_LOGIN);
  private static final String COOKIE_DOMAIN
      = System.getenv(AuthConstants.COOKIE_DOMAIN);
  private static final String DOMAIN
      = sanitizeDomain(COGNITO_DOMAIN);
  private static final String REDIRECT_URI_SAN
      = sanitizeUrl(REDIRECT_URI_RAW);
  private static final Base64.Encoder B64 = Base64.getEncoder();

  private static final URI TOKEN_URI
      = (DOMAIN != null && !DOMAIN.isBlank()) ? CognitoHttpClients.tokenUri(DOMAIN) : null;
  private static final URI OIDC_CONFIG
      = (DOMAIN != null && !DOMAIN.isBlank()) ?
      URI.create(DOMAIN + AuthConstants.WELL_KNOWN_OPENID_CONFIGURATION) : null;

  static {
    try {
      // BASE64 등 코어 워밍
      WarmupCore.base();

      // OIDC / TOKEN 엔드포인트 예열
      if (OIDC_CONFIG != null) WarmupHttp.touch(OIDC_CONFIG);
      if (TOKEN_URI != null)   WarmupHttp.touch(TOKEN_URI);

      try {
        // JWKS(서명 키) 예열
        if (DOMAIN != null && !DOMAIN.isBlank()) {
          String base = DOMAIN.endsWith("/") ?
              DOMAIN.substring(0, DOMAIN.length() - 1) : DOMAIN;
          URI jwks = URI.create(base + "/oauth2/jwks");
          WarmupHttp.touch(jwks);
        }
      } catch (Throwable ignore) {}

      // DNS 사전 해석 (TOKEN / OIDC / DOMAIN)
      try {
        if (TOKEN_URI != null && TOKEN_URI.getHost() != null) {
          InetAddress.getByName(TOKEN_URI.getHost());
        }
      } catch (Throwable ignore) {}
      try {
        if (OIDC_CONFIG != null && OIDC_CONFIG.getHost() != null) {
          InetAddress.getByName(OIDC_CONFIG.getHost());
        }
      } catch (Throwable ignore) {}
      try {
        if (DOMAIN != null && !DOMAIN.isBlank()) {
          java.net.URI d = java.net.URI.create(DOMAIN);
          if (d.getHost() != null) InetAddress.getByName(d.getHost());
        }
      } catch (Throwable ignore) {}

      // DDB 워밍
      String sessionsTable = System.getenv().getOrDefault("SESSIONS_TABLE", "memecommerce-sessions");
      if (sessionsTable != null && !sessionsTable.isBlank()) {
        var ddb = AwsClients.DDB;
        WarmupDdb.warmup(ddb, sessionsTable, "userSub");
      }

      log.info("AuthCallbackHandler static primed: domain={}, tokenUri={}, oidc={}",
          DOMAIN, TOKEN_URI, OIDC_CONFIG);
    } catch (Throwable e) {
      log.warn("AuthCallbackHandler static priming failed: {}", e.toString());
    }
  }

  // ===== 인스턴스 필드 =====
  private final SessionServiceV1 sessionStore;

  public AuthCallbackHandler() {
    this(SessionFactory.getInstance());
  }

  public AuthCallbackHandler(SessionServiceV1 sessionStore) {
    this.sessionStore = sessionStore;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    try {
      Map<String, String> qp = Optional.ofNullable(event.getQueryStringParameters()).orElse(Map.of());

      // OAuth 오류 처리
      String oauthErr = qp.get("error");
      if (oauthErr != null) {
        String desc = Optional.ofNullable(qp.get("error_description")).orElse("");
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(HttpStatusCode.BAD_REQUEST, "OAUTH-ERROR",
                "oauth_error: " + oauthErr + " / " + desc));
      }

      // code 필수
      String code = qp.get("code");
      if (code == null || code.isBlank()) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(HttpStatusCode.BAD_REQUEST, "CODE-ERROR", "missing code"));
      }

      // 필수 ENV 체크
      List<String> missing = new ArrayList<>();
      if (DOMAIN == null || DOMAIN.isBlank()) missing.add("COGNITO_DOMAIN");
      if (COGNITO_CLIENT_ID == null || COGNITO_CLIENT_ID.isBlank()) missing.add("COGNITO_CLIENT_ID");
      if (REDIRECT_URI_SAN == null || REDIRECT_URI_SAN.isBlank()) missing.add("COGNITO_REDIRECT_URI");
      if (!missing.isEmpty()) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(HttpStatusCode.BAD_REQUEST, "MISSING-ENV", "Missing env: " + String.join(", ", missing)));
      }

      // 2) 토큰 교환
      long t0 = System.nanoTime();
      Tokens tokens = null;
      try{
        tokens = exchangeAuthCode(
            COGNITO_CLIENT_ID, COGNITO_CLIENT_SECRET, REDIRECT_URI_SAN, code);
      }catch (IOException | InterruptedException e) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(HttpStatusCode.BAD_REQUEST,
                "AUTH-ERROR", e.getMessage()));
      }

      // 3) sub 추출
      String sub = (tokens.idToken() != null && !tokens.idToken().isBlank())
          ? JwtUtils.getSub(tokens.idToken())
          : JwtUtils.getSubFromAccess(tokens.accessToken());
      if (sub == null || sub.isBlank()) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(HttpStatusCode.INTERNAL_SERVER_ERROR, "JWT-ERROR", "subject claim not found in id/access token"));
      }

      // 4) refresh_token 가드
      if (tokens.refreshToken() == null || tokens.refreshToken().isBlank()) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(HttpStatusCode.INTERNAL_SERVER_ERROR, "JWT-ERROR",
                "refresh_token not issued (check 'offline_access' scope)"));
      }

      // 5) TTL 파싱 (안전)
      int refreshTtlSec;
      try {
        refreshTtlSec = Integer.parseInt(Optional.ofNullable(System.getenv(AuthConstants.REFRESH_TTL_SEC))
            .orElse(AuthConstants.DEFAULT_REFRESH_TTL_SEC));
      } catch (NumberFormatException nfe) {
        refreshTtlSec = Integer.parseInt(AuthConstants.DEFAULT_REFRESH_TTL_SEC);
      }

      // 6) 모바일/웹 환경 분리된 세션 생성
      /**
       *  #1 현재는 sessionType의 구분점 web.domain.com / app.domain.com 분리를 하지 않은 상황
       *  WEB_PREFIX_SESSION_ID로 고정
      */
      String sessionType = SessionConstants.WEB_PREFIX_SESSION_ID;
      long t1 = System.nanoTime();
      SessionDto session = sessionStore.create(
          sub, sessionType, tokens.refreshToken(), refreshTtlSec);
      long t2 = System.nanoTime();

      log.info("timings: token={}ms, ddb={}ms",
          (t1 - t0) / 1_000_000, (t2 - t1) / 1_000_000);

      // 7) 리다이렉트 & 쿠키
      List<String> setCookies = new ArrayList<>();
      setCookies.add(
          CookieUtils.buildCookie(
              AuthConstants.SESSION_ID, session.getSessionId(),
              session.sessionTtlSec(), COOKIE_DOMAIN, true));

      // OIDC 로그인 표준은 303 리디렉션이지만, httpBody에 accessToken을 못 내려주기에
      // 303 -> 200 수정 및 AccessToken을 내려주고, 메모리 관리하는 방식으로 수정
      log.info("test accessToken : "+tokens.accessToken());
      String body = new JSONObject()
          .put("ok", true)
          .put("accessToken", tokens.accessToken())
          .put("idToken", tokens.idToken())
          .put("expiresIn", tokens.expiresInSec())
          .toString();

      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonOkWithCreds(body).withCookies(setCookies));

    } catch (Exception e) {
      log.error("AuthCallback error", e);
      String msg = (e.getMessage() != null) ? e.getMessage() : e.getClass().getSimpleName();
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(HttpStatusCode.BAD_REQUEST, "AUTH-ERROR", msg));
    }
  }

  private Tokens exchangeAuthCode(
      String clientId, String clientSecret, String redirectUri, String code) throws Exception {
    // 정적 TOKEN_URI 우선 사용(없으면 계산)
    URI tokenUri = TOKEN_URI;
    if (TOKEN_URI == null) {
      throw new IllegalStateException(
          "TOKEN_URI not initialized (check COGNITO_DOMAIN)");
    }

    // x-www-form-urlencoded 인코딩
    String form = "grant_type=authorization_code"
        + "&code=" + URLEncoder.encode(code, StandardCharsets.UTF_8)
        + "&redirect_uri=" + URLEncoder.encode(redirectUri, StandardCharsets.UTF_8);

    String auth = buildBasicIfHasSecret(clientId, clientSecret);

    // Cognito accessToken은 access_token : value
    HttpTextResponse res
        = CognitoHttpClients.sendForm(tokenUri, form, auth);
    log.info("res : {}", GatewayHttpResponse.toJson(res));
    String body = res.getBody();

    JSONObject json = new JSONObject(body);
    String accessToken = json.optString(
        AuthConstants.ACCESS_TOKEN, null);
    if (accessToken == null || accessToken.isBlank()) {
      log.warn("token exchange failed (no access_token). body={}",
          body != null ? body.substring(0, Math.min(300, body.length())) : "null");
      throw new IOException("token exchange failed: no access_token");
    }
    // server 사용 방식은 accessToken이기에 access_token -> accessToken 변경
    return new Tokens(
        accessToken,
        json.optString(AuthConstants.ID_TOKEN, null),
        json.optString(AuthConstants.REFRESH_TOKEN, null),
        json.optInt(AuthConstants.EXPIRES_IN, 3600));
  }

  private static String sanitizeDomain(String s) {
    if (s == null) return null;
    String t = s.trim()
        .replace("\u200B", "")
        .replace("\u200C", "")
        .replace("\u200D", "")
        .replace("\uFEFF", "")
        .replace("\"", "");
    if (t.endsWith("/")) t = t.substring(0, t.length() - 1);
    return t;
  }

  private static String sanitizeUrl(String s) {
    if (s == null) return null;
    String t = s.trim()
        .replace("\u200B", "")
        .replace("\u200C", "")
        .replace("\u200D", "")
        .replace("\uFEFF", "")
        .replace("\"", "");
    return t;
  }

  private String buildBasicIfHasSecret(String clientId, String clientSecret) {
    if (clientSecret == null || clientSecret.isBlank()) return null;
    return AuthConstants.BASIC + B64
        .encodeToString((clientId + ":" + clientSecret).getBytes(StandardCharsets.UTF_8));
  }
}

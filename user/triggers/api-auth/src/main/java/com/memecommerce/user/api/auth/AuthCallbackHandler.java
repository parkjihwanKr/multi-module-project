// file: user/api/user-api/src/main/java/com/memecommerce/user/api/auth/AuthCallbackHandler.java
package com.memecommerce.user.api.auth;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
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
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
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
  private static String REDIRECT_AFTER_LOGIN = System.getenv(AuthConstants.REDIRECT_AFTER_LOGIN);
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

  // 싱글톤 ObjectMapper
  private static final ObjectMapper OM = JsonMapper.builder()
      .serializationInclusion(JsonInclude.Include.NON_NULL)
      .build();

  // ===== static warmup =====
  static {
    try {
      WarmupCore.base();
      if (OIDC_CONFIG != null) CognitoHttpClients.warmupTouch(OIDC_CONFIG);
      if (TOKEN_URI != null)   CognitoHttpClients.warmupTouch(TOKEN_URI);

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
    long entire_time_0 = System.nanoTime();
    // check lambda alias
    log.info("lambda qualifier version={}", context.getFunctionVersion());
    try {
      Map<String, String> qp = Optional.ofNullable(event.getQueryStringParameters()).orElse(Map.of());
      // Hosted UI 에러 바운스
      String oauthErr = qp.get("error");
      if (oauthErr != null) {
        String desc = Optional.ofNullable(qp.get("error_description")).orElse("");
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(HttpStatusCode.BAD_REQUEST, "OAUTH-ERROR",
                "oauth_error=" + oauthErr + " / " + desc));
      }

      // code & state
      String code = qp.get("code");
      if (code == null || code.isBlank()) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(HttpStatusCode.BAD_REQUEST, "CODE-ERROR", "missing code"));
      }

      // 필수 ENV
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
      // #1 처리 속도 테스트
      long t0 = System.nanoTime();
      Tokens tokens;
      try {
        tokens = exchangeAuthCode(COGNITO_CLIENT_ID, COGNITO_CLIENT_SECRET, REDIRECT_URI_SAN, code);
      } catch (IOException | InterruptedException ex) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(HttpStatusCode.BAD_REQUEST, "TOKEN-EXCHANGE-FAILED", ex.getMessage()));
      }
      long t1 = System.nanoTime();

      // 2) sub
      String sub = (tokens.idToken() != null && !tokens.idToken().isBlank())
          ? JwtUtils.getSub(tokens.idToken())
          : JwtUtils.getSubFromAccess(tokens.accessToken());
      if (sub == null || sub.isBlank()) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(HttpStatusCode.INTERNAL_SERVER_ERROR, "JWT-ERROR", "subject claim not found"));
      }

      // 3) refresh_token guard
      if (tokens.refreshToken() == null || tokens.refreshToken().isBlank()) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(
                HttpStatusCode.INTERNAL_SERVER_ERROR, "JWT-ERROR",
                "refresh_token not issued (check 'offline_access' scope)"));
      }

      // 4) TTL
      int refreshTtlSec;
      try {
        refreshTtlSec = Integer.parseInt(Optional.ofNullable(System.getenv(AuthConstants.REFRESH_TTL_SEC))
            .orElse(AuthConstants.DEFAULT_REFRESH_TTL_SEC));
      } catch (NumberFormatException nfe) {
        refreshTtlSec = Integer.parseInt(AuthConstants.DEFAULT_REFRESH_TTL_SEC);
      }

      // 5) 세션 생성
      String sessionType = SessionConstants.WEB_PREFIX_SESSION_ID;
      long t2 = System.nanoTime();
      SessionDto session
          = sessionStore.create(
              sub, sessionType, tokens.refreshToken(), refreshTtlSec);
      long t3 = System.nanoTime();

      // 6) 쿠키
      var setCookies = new ArrayList<String>();
      setCookies.add(CookieUtils.buildCookie(AuthConstants.SESSION_ID, session.getSessionId(),
          session.sessionTtlSec(), COOKIE_DOMAIN, true));

      // 7-1) 성공 헤더 응답
      long tokenMs = (t1 - t0) / 1_000_000;
      long ddbMs   = (t3 - t2) / 1_000_000;

      Map<String, String> header = new HashMap<>();
      header.put("Content-Type", "application/json; charset=UTF-8");
      header.put("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
      header.put("Pragma", "no-cache");
      header.put("Server-Timing", "token;dur=" + tokenMs + ", ddb;dur=" + ddbMs);
      header.put("Timing-Allow-Origin", "https://dev.baegobiseu.com");

      // 7-2) 성공 바디 응답 (민감 토큰 로그 금지 / 캐시 금지)
      ObjectNode bodyNode = OM.createObjectNode();
      bodyNode.put("accessToken", tokens.accessToken());
      bodyNode.put("idToken", tokens.idToken());
      bodyNode.put("expiresIn", tokens.expiresInSec());
      String body = OM.writeValueAsString(bodyNode);

      long entire_time_1 = System.nanoTime();
      log.info("callback execute time : "+(entire_time_1 - entire_time_0) / 1_000_000);
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse
              .jsonOkWithCreds(body)
              .withHeader(header)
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
    log.info("TOKEN_URI : {}, DOMAIN : {}", TOKEN_URI, DOMAIN);
    if (TOKEN_URI == null) {
      throw new IllegalStateException("TOKEN_URI not initialized (check COGNITO_DOMAIN)");
    }
    long t0 = System.nanoTime();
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

    long t1 = System.nanoTime();
    HttpTextResponse res = CognitoHttpClients.sendForm(TOKEN_URI, form, auth);
    long t2 = System.nanoTime();

    log.info("token-xchg timings: buildForm={}ms, http={}ms",
        (t1 - t0)/1_000_000, (t2 - t1)/1_000_000);

    int sc = res.getStatusCode();
    if (sc / 100 != 2) {
      String body = res.getBody();
      log.warn("token exchange failed: status={}, body={}", sc,
          body != null ? body.substring(0, Math.min(300, body.length())) : "null");
      throw new IOException("cognito returned " + sc + " :: " +
          (body != null ? body.substring(0, Math.min(300, body.length())) : "null"));
    }

    String body = res.getBody();

    // 공식 문서가 ‘Jackson Streaming API가 메모리·CPU 오버헤드가 가장 낮다’고 명시
    JsonNode root = OM.readTree(body);
    String access = optText(root, AuthConstants.ACCESS_TOKEN);
    if (access == null || access.isBlank()){
      throw new IOException("token exchange failed: no access_token");
    }
    return new Tokens(
        access,
        optText(root, AuthConstants.ID_TOKEN),
        optText(root, AuthConstants.REFRESH_TOKEN),
        root.path(AuthConstants.EXPIRES_IN).asInt(3600));
  }

  static String optText(JsonNode n, String f) {
    JsonNode v = n.get(f);
    return (v == null || v.isNull()) ? null : v.asText(null);
  }
}

package com.memecommerce.user.api.auth;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.memecommerce.common.aws.AwsClients;
import com.memecommerce.common.jwt.CookieUtils;
import com.memecommerce.common.sessions.entity.Session;
import com.memecommerce.common.sessions.entity.SessionDto;
import com.memecommerce.common.sessions.factory.SessionFactory;
import com.memecommerce.common.sessions.service.SessionServiceV1;
import com.memecommerce.common.warmup.cognito.CognitoHttpClients;
import com.memecommerce.common.warmup.core.WarmupCore;
import com.memecommerce.common.warmup.ddb.WarmupDdb;
import com.memecommerce.common.warmup.gateway.GatewayHttpResponse;
import com.memecommerce.common.warmup.http.WarmupHttp;
import com.memecommerce.platform.adapters.lambda.GatewayResponsesV2;
import com.memecommerce.user.api.auth.dto.Tokens;
import com.memecommerce.user.api.auth.utils.AuthConstants;
import com.memecommerce.user.api.auth.utils.NetSanitizers;
import com.memecommerce.user.api.auth.utils.SecretUtils;
import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.http.HttpStatusCode;

@Slf4j
public class RefreshHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  /**
   * Cognito domain은 custom domain으로 사용하지 말 것 -> 전파 시간에 따라 0.3s~0.6s 지연 가능성
   * COGNITO_DOMAIN : https://dev.auth.ap-northeast-2.amazoncognito.com
   * COGNITO_CLIENT_ID : masking info
   * COGNITO_CLIENT_SECRET : masking info
   * COOKIE_DOMAIN : .dev.baegobiseu.com
   * */
  private final String domain
      = System.getenv(AuthConstants.COGNITO_DOMAIN);
  private final String clientId
      = System.getenv(AuthConstants.COGNITO_CLIENT_ID);
  private final String clientSecret
      = System.getenv(AuthConstants.COGNITO_CLIENT_SECRET);
  private final String cookieDomain
      = System.getenv(AuthConstants.COOKIE_DOMAIN);
  private static final String BASIC_AUTH =
      (System.getenv(AuthConstants.COGNITO_CLIENT_SECRET) == null
          || System.getenv(AuthConstants.COGNITO_CLIENT_SECRET).isBlank())
          ? null
          : AuthConstants.BASIC + Base64.getEncoder().encodeToString(
              (System.getenv(AuthConstants.COGNITO_CLIENT_ID) + ":" +
                  System.getenv(AuthConstants.COGNITO_CLIENT_SECRET))
                  .getBytes(StandardCharsets.UTF_8));
  private final boolean secureCookie = true;

  private static final String DOMAIN =
      NetSanitizers.sanitizeDomain(System.getenv(AuthConstants.COGNITO_DOMAIN));

  private static final URI TOKEN_URI =
      (DOMAIN != null && !DOMAIN.isBlank()) ? CognitoHttpClients.tokenUri(DOMAIN) : null;

  private static final URI OIDC_CONFIG =
      (DOMAIN != null && !DOMAIN.isBlank())
          ? URI.create(DOMAIN + AuthConstants.WELL_KNOWN_OPENID_CONFIGURATION)
          : null;

  private static final ObjectMapper OM = JsonMapper.builder()
      .serializationInclusion(JsonInclude.Include.NON_NULL)
      .build();

  private final SessionServiceV1 sessionStore;

  public RefreshHandler() { this(SessionFactory.getInstance()); }
  public RefreshHandler(SessionServiceV1 sessionStore) {
    this.sessionStore = sessionStore;
  }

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

      // Json
      var ping = OM.createObjectNode().put("ok", true).put("ts", System.currentTimeMillis());
      String s = OM.writeValueAsString(ping);
      OM.readTree(s);

      // DDB warmup (sessions)
      String sessionsTable = System.getenv().getOrDefault("SESSIONS_TABLE", "memecommerce-sessions");
      if (sessionsTable != null && !sessionsTable.isBlank()) {
        WarmupDdb.warmup(AwsClients.DDB, sessionsTable, "userSub");
      }

      log.info("RefreshHandler static primed: domain={}, tokenUri={}, oidc={}", DOMAIN, TOKEN_URI, OIDC_CONFIG);
    } catch (Throwable e) {
      log.warn("RefreshHandler static priming failed: {}", e.toString());
    }
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    try {
      long entire_t0 = System.nanoTime();
      var cookies
          = CookieUtils.parseCookies(event.getCookies(), CookieUtils.headerCookie(event));

      String sessionId = cookies.get(AuthConstants.SESSION_ID);
      if (sessionId == null || sessionId.isBlank()) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(HttpStatusCode.UNAUTHORIZED,
                "UNAUTHORIZED", "missing cookie sessionId"));
      }

      // 1) 세션 조회 → refresh_token 확보
      Session sessionRecord = sessionStore.findById(sessionId);
      // NPE 방지
      if (sessionRecord == null || sessionRecord.getRefreshToken() == null
          || sessionRecord.getRefreshToken().isBlank()) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(HttpStatusCode.UNAUTHORIZED,
                "UNAUTHORIZED", "invalid session"));
      }

      long now = System.currentTimeMillis();
      long expiresAt = sessionRecord.getExpiresAt();

      if (expiresAt > 0 && expiresAt < 3_000_000_000L) {
        expiresAt *= 1000L; // sec → ms
      }

      long remainingMs = expiresAt - now - 5000L;

      // 첫 로그인 마커 쿠키(s_new) 또는 충분한 TTL이면 fast-path로 스킵
      String newMark = cookies.get("s_new");

      Map<String, String> qps = event.getQueryStringParameters();
      boolean force = qps != null
          && "true".equalsIgnoreCase(qps.getOrDefault("force", "false"));

      final long MIN_REMAINING_OK_MS = 10 * 60000L; // 10m
      boolean plentyLeft = remainingMs >= MIN_REMAINING_OK_MS;

      log.info("refresh cookies: s_new={}, session_id={}",
          cookies.get("s_new"), cookies.get(AuthConstants.SESSION_ID));
      log.info("remainingMs={}, force={}", remainingMs, force);
      if (!force &&  plentyLeft) {
        List<String> setCookies = new ArrayList<>();
        deleteMarkCookie(setCookies);
        var headers = new HashMap<String, String>();
        headers.put("Cache-Control", "no-store");
        headers.put("Server-Timing", "refresh;desc=skipped;dur=0");

        ObjectNode fast = OM.createObjectNode()
            .put(AuthConstants.OK, true)
            .put("skipped", true)
            .put(AuthConstants.EXPIRES_IN, Math.max(0, (int) (remainingMs / 1000)));

        long entire_t1a = System.nanoTime();
        log.info("[RefreshHandler fast-path] {} ms", (entire_t1a - entire_t0) / 1000000);
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse
                .jsonOkWithCreds(OM.writeValueAsString(fast))
                .withHeader("Cache-Control", "no-store")
                .withHeader("Server-Timing", "refresh;desc=skipped;dur=0")
                .withCookies(setCookies));
      }

      // 2) Cognito에 refresh grant
      Tokens newTokens = refreshWithCognito(sessionRecord.getRefreshToken());
      // log.info("accessToken : {}, refreshToken : {}, idToken {}",
      //     SecretUtils.mask(newTokens.accessToken()),
      //     SecretUtils.mask(newTokens.refreshToken()),
      //    SecretUtils.mask(newTokens.idToken()));

      // 3) 세션 회전(단일 세션: userSub 기준 Upsert)
      long rotate_token_t0 = System.nanoTime();
      SessionDto rotatedTokenDto = sessionStore.rotate(
          sessionRecord.getUserSub(), newTokens.refreshToken(), newTokens.expiresInSec());
      // log.info(GatewayHttpResponse.toJson(rotatedTokenDto));

      long rotate_token_t1 = System.nanoTime();
      log.info("[session rotate] entire time : {}",
          (rotate_token_t1 - rotate_token_t0) / 1_000_000 );

      // 4) 쿠키 재설정
      List<String> setCookies = new ArrayList<>();
      // 단일 세션 정책에서는 SESSION_ID 값을 userSub로 두면 findByUserSub 흐름이 일관됩니다.
      setCookies.add(CookieUtils.buildCookie(
          AuthConstants.SESSION_ID, rotatedTokenDto.getSessionId(),
          rotatedTokenDto.sessionTtlSec(), cookieDomain, secureCookie));

      // log.info("accessToken : {}", SecretUtils.mask(newTokens.accessToken()));

      ObjectNode bodyNode = OM.createObjectNode()
          .put(AuthConstants.OK, true)
          .put(AuthConstants.EXPIRES_IN, rotatedTokenDto.sessionTtlSec())
          .put("accessToken", newTokens.accessToken());
      if (newTokens.idToken() != null && !newTokens.idToken().isBlank()) {
        bodyNode.put("idToken", newTokens.idToken());
      }
      String body = OM.writeValueAsString(bodyNode);
      deleteMarkCookie(setCookies);
      long entire_t1 = System.nanoTime();
      log.info(
          "[RefreshHandler] entire time : {}", (entire_t1 - entire_t0) / 1_000_000);
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse
              .jsonOkWithCreds(body)
              .withHeader("Cache-Control", "no-store")
              .withCookies(setCookies));
    } catch (Exception e) {
      log.error("error details : "+ e.getMessage());
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(
              HttpStatusCode.INTERNAL_SERVER_ERROR,
              "SERVER-ERROR", e.getMessage()));
    }
  }

  private Tokens refreshWithCognito(String refreshToken) throws Exception {
    long refresh_t0 = System.nanoTime();
    String tokenUrl = domain + AuthConstants.OAUTH2_TOKEN_URL;

    var form = new StringBuilder()
        .append("grant_type=").append(AuthConstants.REFRESH_TOKEN)
        .append("&client_id=").append(CookieUtils.urlEnc(clientId))
        .append("&refresh_token=").append(CookieUtils.urlEnc(refreshToken));

    // 예열된 HttpClient를 재사용
    HttpClient client = WarmupHttp.getClient();
    HttpRequest req = null;
    if (BASIC_AUTH != null && !BASIC_AUTH.isBlank()) {
      req = HttpRequest.newBuilder(URI.create(tokenUrl))
          .header(AuthConstants.CONTENT_TYPE,
              AuthConstants.APPLICATION_X_WWW_FORM_URLENCODED)
          .header("Accept", "application/json")
          .header(AuthConstants.AUTHORIZATION, BASIC_AUTH)
          .POST(HttpRequest.BodyPublishers.ofString(form.toString(), StandardCharsets.UTF_8))
          .build();
    }else{
      req = HttpRequest.newBuilder(URI.create(tokenUrl))
          .header(AuthConstants.CONTENT_TYPE,
              AuthConstants.APPLICATION_X_WWW_FORM_URLENCODED)
          .header("Accept", "application/json")
          .POST(HttpRequest.BodyPublishers.ofString(form.toString(), StandardCharsets.UTF_8))
          .build();
    }
    HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());
    if (res.statusCode() != 200){
      throw new RuntimeException("refresh failed: " + res.body());
    }

    // #1 Refresh 과정에서 Cogntio에서 발급 받는 { id_token : null }의 가능성이 확인
    ObjectNode json = (ObjectNode) OM.readTree(res.body());

    long refresh_t1 = System.nanoTime();
    log.info("[refreshWithAuthCognito] entire time : {}",
        (refresh_t1 - refresh_t0) / 1_000_000 );
    return new Tokens(
        json.get(AuthConstants.ACCESS_TOKEN).asText(),
        json.hasNonNull(AuthConstants.ID_TOKEN)
            ? json.get(AuthConstants.ID_TOKEN).asText() : null,
        json.hasNonNull(AuthConstants.REFRESH_TOKEN)
            ? json.get(AuthConstants.REFRESH_TOKEN).asText() : refreshToken,
        json.has(AuthConstants.EXPIRES_IN)
            ? json.get(AuthConstants.EXPIRES_IN).asInt(600) : 600
    );
  }

  private void deleteMarkCookie(List<String> setCookies){
    setCookies.add(
        CookieUtils.buildCookie(
            "s_new", "", 0, cookieDomain, secureCookie));
  }
}

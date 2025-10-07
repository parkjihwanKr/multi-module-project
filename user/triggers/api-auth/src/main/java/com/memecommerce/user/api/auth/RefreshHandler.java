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
import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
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
  private final boolean secureCookie = true;
  private static final String BASIC_AUTH =
      (System.getenv(AuthConstants.COGNITO_CLIENT_SECRET) == null
          || System.getenv(AuthConstants.COGNITO_CLIENT_SECRET).isBlank())
          ? null
          : AuthConstants.BASIC + Base64.getEncoder().encodeToString(
              (System.getenv(AuthConstants.COGNITO_CLIENT_ID) + ":" +
                  System.getenv(AuthConstants.COGNITO_CLIENT_SECRET))
                  .getBytes(StandardCharsets.UTF_8));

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

  private static final HttpClient HTTP_CLIENT
      = WarmupHttp.getClient();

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
      var ping =
          OM.createObjectNode()
              .put("ok", true)
              .put("ts", System.currentTimeMillis());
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
      log.info("[RefreshHandler] handleRequest start");
      var cookies = CookieUtils.parseCookies(event.getCookies(), CookieUtils.headerCookie(event));
      String sessionId = cookies.get(AuthConstants.SESSION_ID);
      if (sessionId == null || sessionId.isBlank()) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(HttpStatusCode.UNAUTHORIZED, "UNAUTHORIZED", "missing cookie session_id"));
      }

      // 1) 세션 조회
      long f_t_time_0 = System.nanoTime();
      log.info("[RefreshHandler] sessionRecord find token start");
      Session sessionRecord = sessionStore.findById(sessionId);
      if (sessionRecord == null || sessionRecord.getRefreshToken() == null || sessionRecord.getRefreshToken().isBlank()) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(HttpStatusCode.UNAUTHORIZED, "UNAUTHORIZED", "invalid session"));
      }
      long f_t_time_1 = System.nanoTime();
      long endTime_f_t = (f_t_time_1-f_t_time_0) / 1000000;
      log.info("[RefreshHandler] sessionRecord find token end time : {}ms", endTime_f_t);

      // 2) Cognito에 refresh grant
      long g_t_time_0 = System.nanoTime();
      Tokens newTokens = refreshWithCognito(sessionRecord.getRefreshToken());
      long g_t_time_1 = System.nanoTime();
      long endTime_t = (g_t_time_1-g_t_time_0) / 1000000;
      log.info("[RefreshHandler] sessionRecord generate token end time : {}ms", endTime_t);

      // 3) 세션 회전 (userSub 단일 세션 가정)
      long r_t_time_0 = System.nanoTime();
      SessionDto rotated;
      if (newTokens.hasNewRefreshToken(sessionRecord.getRefreshToken())) {
        log.info("[RefreshHandler] hasNewRefreshToken start");
        // 회전(새 session_id 생성)
        rotated = sessionStore.rotate(
            sessionRecord.getUserSub(), newTokens.refreshToken(), newTokens.expiresInSec());
      } else {
        log.info("[RefreshHandler] extendTtl start");
        rotated = sessionStore.extendTtl(
            sessionRecord.getUserSub(), "web",
            sessionId, newTokens.expiresInSec());
      }
      long r_t_time_1 = System.nanoTime();
      // rotate_token = r_t
      long endTime_r_t = (r_t_time_1-r_t_time_0) / 1000000;
      log.info("[RefreshHandler] sessionRecord generate token end time : {}ms", endTime_r_t);

      // 4) 쿠키 재설정
      List<String> setCookies = new ArrayList<>();
      setCookies.add(CookieUtils.buildCookie(
          AuthConstants.SESSION_ID, rotated.getSessionId(),
          rotated.sessionTtlSec(), cookieDomain, secureCookie));
      // 정책상 항상 s_new 제거하고 싶으면 다음 줄 활성화
      // setCookies.add(CookieUtils.buildCookie("s_new", "", 0, cookieDomain, secureCookie));

      ObjectNode bodyNode = OM.createObjectNode()
          .put(AuthConstants.OK, true)
          .put(AuthConstants.EXPIRES_IN, rotated.sessionTtlSec())
          .put("accessToken", newTokens.accessToken());
      if (newTokens.idToken() != null && !newTokens.idToken().isBlank()) {
        bodyNode.put("idToken", newTokens.idToken());
      }

      log.info("generate bodyNode : {}", bodyNode);
      log.info("generate setCookies : {}", setCookies);
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonOkWithCreds(OM.writeValueAsString(bodyNode))
              .withHeader("Cache-Control", "no-store")
              .withCookies(setCookies));

    } catch (RefreshException e) {
      // Cognito 4xx 등은 여기로 들어옴 → 401/400 등으로 그대로 내려줌
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(e.httpStatus(), "REFRESH-ERROR", e.getMessage()));
    } catch (Exception e) {
      log.error("refresh error", e);
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(HttpStatusCode.INTERNAL_SERVER_ERROR, "SERVER-ERROR", e.getMessage()));
    }
  }

  private Tokens refreshWithCognito(String refreshToken) throws Exception {
    String tokenUrl = domain + AuthConstants.OAUTH2_TOKEN_URL;

    final boolean useBasic = BASIC_AUTH != null && !BASIC_AUTH.isBlank();
    final String encTok = CookieUtils.urlEnc(refreshToken);

    // Basic 사용 시 폼 바디 최소화 (client_id/secret 넣지 않음)
    // Public(Secret 없음)일 때만 client_id를 바디에 포함
    final byte[] bodyBytes;
    if (useBasic) {
      // Confidential: Authorization: Basic ... 만 사용, 바디는 최소
      bodyBytes = ("grant_type=refresh_token&refresh_token=" + encTok)
          .getBytes(StandardCharsets.UTF_8);
    } else {
      // Public: client_id를 바디에 포함
      String encCid = CookieUtils.urlEnc(clientId);
      bodyBytes = ("grant_type=refresh_token&client_id=" + encCid + "&refresh_token=" + encTok)
          .getBytes(StandardCharsets.UTF_8);
    }

    HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(tokenUrl))
        .header(AuthConstants.CONTENT_TYPE, AuthConstants.APPLICATION_X_WWW_FORM_URLENCODED + "; charset=UTF-8")
        .header("Accept", "application/json")
        .header("Accept-Encoding", "gzip")
        .POST(HttpRequest.BodyPublishers.ofByteArray(bodyBytes));

    if (useBasic) builder.header(AuthConstants.AUTHORIZATION, BASIC_AUTH);

    HttpResponse<String> res
        = HTTP_CLIENT.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    int sc = res.statusCode();
    if (sc != 200) {
      String body = res.body();
      log.warn("refresh failed: status={} body={}", sc,
          body != null ? body.substring(0, Math.min(512, body.length())) : "null");
      // 4xx는 클라이언트 오류(401/400)로 매핑, 그 외는 500
      int mapped = (sc >= 400 && sc < 500)
          ? HttpStatusCode.UNAUTHORIZED
          : HttpStatusCode.INTERNAL_SERVER_ERROR;
      throw new RefreshException(mapped, "cognito " + sc);
    }

    ObjectNode json = (ObjectNode) OM.readTree(res.body());
    return new Tokens(
        json.get(AuthConstants.ACCESS_TOKEN).asText(),
        json.hasNonNull(AuthConstants.ID_TOKEN) ? json.get(AuthConstants.ID_TOKEN).asText() : null,
        json.hasNonNull(AuthConstants.REFRESH_TOKEN) ? json.get(AuthConstants.REFRESH_TOKEN).asText() : refreshToken,
        json.has(AuthConstants.EXPIRES_IN) ? json.get(AuthConstants.EXPIRES_IN).asInt(600) : 600
    );
  }

  static final class RefreshException extends RuntimeException {
    private final int httpStatus;
    RefreshException(int httpStatus, String message) {
      super(message);
      this.httpStatus = httpStatus;
    }
    int httpStatus() { return httpStatus; }
  }
}

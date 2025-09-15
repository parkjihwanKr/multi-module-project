package com.memecommerce.api.auth;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.api.auth.dto.Tokens;
import com.memecommerce.api.auth.utils.AuthConstants;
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
import java.net.URI;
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
    try{
      // BASE64
      WarmupCore.base();
      if (OIDC_CONFIG != null) {
        WarmupHttp.touch(OIDC_CONFIG);
      }
      String sessionsTable = System.getenv().getOrDefault(
          "SESSIONS_TABLE", "memecommerce-sessions");
      if (sessionsTable != null && !sessionsTable.isBlank()) {
         var ddb = AwsClients.DDB;                 // 공용 DDB 클라(당신 코드 기준)
         WarmupDdb.warmup(ddb, sessionsTable, "userSub");
      }
      log.info("AuthCallbackHandler static primed: domain={}, tokenUri={}, oidc={}",
          DOMAIN, TOKEN_URI, OIDC_CONFIG);
    }catch (Throwable e) {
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
      Tokens tokens = exchangeAuthCode(
          COGNITO_CLIENT_ID, COGNITO_CLIENT_SECRET, REDIRECT_URI_SAN, code);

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
      setCookies.add(CookieUtils.buildCookie(AuthConstants.SESSION_ID, session.getSessionId(),
          session.sessionTtlSec(), COOKIE_DOMAIN, true));

      GatewayHttpResponse gatewayResponse = GatewayHttpResponse.redirect(
              (REDIRECT_AFTER_LOGIN != null ? REDIRECT_AFTER_LOGIN : REDIRECT_URI_SAN), 303)
          .withCookies(setCookies);

      context.getLogger().log("gatewayResponse : " + GatewayHttpResponse.toJson(gatewayResponse));
      return GatewayResponsesV2.toGateway(gatewayResponse);

    } catch (Exception e) {
      log.error("AuthCallback error", e);
      String msg = (e.getMessage() != null) ? e.getMessage() : e.getClass().getSimpleName();
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(HttpStatusCode.BAD_REQUEST, "AUTH-ERROR", msg));
    }
  }

  private Tokens exchangeAuthCode(
      String clientId, String clientSecret, String redirectUri, String code) throws Exception {

    String auth = buildBasicIfHasSecret(clientId, clientSecret);
    String form = new StringBuilder()
        .append("grant_type=authorization_code")
        .append("&code=").append(CookieUtils.urlEnc(code))
        .append("&redirect_uri=").append(CookieUtils.urlEnc(redirectUri))
        .append("&client_id=").append(CookieUtils.urlEnc(clientId))
        .toString();

    HttpTextResponse res = CognitoHttpClients.sendForm(TOKEN_URI, form, auth);
    int sc = res.getStatusCode();
    String body = res.getBody();

    if (sc != 200) {
      // 1) JSON 에러 필드 추출 (없으면 null)
      String err = null, desc = null;
      try {
        var j = new org.json.JSONObject(body == null ? "{}" : body);
        err  = j.optString("error", null);
        desc = j.optString("error_description", null);
      } catch (Exception ignore) {}

      // 2) 유용한 헤더(추적용) 추출
      String reqId = firstHeader(res.getHeaders(),
          "x-amzn-requestid", "x-amzn-RequestId", "x-amz-cognito-request-id",
          "x-request-id");

      // 3) 구조화 경고 로그 (민감값 제외)
      log.warn("cognito token failed: status={}, error={}, desc={}, reqId={}, hints={{basicAuth?={}, redirectUri='{}'}}",
          sc, nullSafe(err), oneLine(desc), reqId, (auth != null), redirectUri);

      // 4) 예외 메시지(개발 모드만 상세 노출)
      if (isDev()) {
        throw new IllegalStateException(
            "token exchange failed: " + sc +
                (err != null ? " (" + err + (desc != null ? ": " + truncate(desc, 160) : "") + ")" : ""));
      } else {
        throw new IllegalStateException("token exchange failed: " + sc);
      }
    }

    var json = new org.json.JSONObject(body);
    return new Tokens(
        json.getString("access_token"),
        json.optString("id_token", null),
        json.optString("refresh_token", null),
        json.optInt("expires_in", 3600));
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
  private static String firstHeader(Map<String, List<String>> headers, String... keys) {
    if (headers == null) return null;
    for (String k : keys) {
      for (var e : headers.entrySet()) {
        if (e.getKey() != null && e.getKey().equalsIgnoreCase(k)) {
          var v = e.getValue();
          return (v != null && !v.isEmpty()) ? v.get(0) : null;
        }
      }
    }
    return null;
  }
  private static boolean isDev() {
    return "dev".equalsIgnoreCase(System.getenv("APP_STAGE"));
  }
  private static String truncate(String s, int n) { return s != null && s.length() > n ? s.substring(0, n) + "..." : s; }
  private static String oneLine(String s) { return s == null ? null : s.replace("\r"," ").replace("\n"," "); }
  private static String nullSafe(String s) { return s == null ? "(none)" : s; }
}

package com.memecommerce.api.auth;

import static com.memecommerce.common.http.CognitoHttpClients.COGNITO;
import static com.memecommerce.common.http.CognitoHttpClients.tokenUri;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.api.auth.dto.Tokens;
import com.memecommerce.api.auth.utils.AuthConstants;
import com.memecommerce.common.http.CognitoHttpClients;
import java.net.http.HttpResponse;
import com.memecommerce.common.sessions.entity.SessionDto;
import com.memecommerce.common.sessions.factory.SessionFactory;
import com.memecommerce.common.sessions.service.SessionServiceV1;
import com.memecommerce.common.utils.CookieUtils;
import com.memecommerce.common.utils.JwtUtils;
import com.memecommerce.platform.adapters.lambda.GatewayResponsesV2;
import com.memecommerce.common.http.GatewayHttpResponse;
import java.net.URI;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import software.amazon.awssdk.http.HttpStatusCode;

@Slf4j
public class AuthCallbackHandler implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  // 환경변수(원본) — 이후 sanitize 해서 사용
  private final String domainRaw
      = System.getenv(AuthConstants.COGNITO_DOMAIN);
  private final String clientId
      = Optional.ofNullable(System.getenv(AuthConstants.COGNITO_CLIENT_ID))
      .map(String::trim).orElse(null);
  private final String clientSecret
      = Optional.ofNullable(System.getenv(AuthConstants.COGNITO_CLIENT_SECRET))
      .map(String::trim).orElse(null);
  private final String redirectUriRaw
      = System.getenv(AuthConstants.REDIRECT_URI);
  private final String redirectAfter
      = System.getenv(AuthConstants.REDIRECT_AFTER_LOGIN);
  private final String cookieDomain
      = System.getenv().getOrDefault(
          AuthConstants.COOKIE_DOMAIN, ".dev.baegobiseu.com");

  private final SessionServiceV1 sessionStore;

  private static volatile URI TOKEN_URI;     // 재사용
  private static volatile URI OIDC_CONFIG;   // 워밍용
  public AuthCallbackHandler() {
    this(SessionFactory.fromEnv());
    try{
      String domain = sanitizeDomain(System.getenv(AuthConstants.COGNITO_DOMAIN));
      if (domain != null && !domain.isBlank()) {
        TOKEN_URI = tokenUri(domain);                        // HttpClients.tokenUri(...)
        OIDC_CONFIG = URI.create(domain + "/.well-known/openid-configuration");
      }
      warmUpCognito();
      log.info("AuthCallbackHandler init; this={}, sessionStore={}, tokenUri={}",
          System.identityHashCode(this),
          System.identityHashCode(sessionStore),
          TOKEN_URI);
    }catch (Exception e){
      GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(
              HttpStatusCode.BAD_REQUEST,
              "BAD_REQUEST", e.getMessage()));
    }
  }

  public AuthCallbackHandler(SessionServiceV1 sessionStore) {
    this.sessionStore = sessionStore;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    try {
      Map<String, String> qp = Optional.ofNullable(event.getQueryStringParameters()).orElse(Map.of());
      String oauthErr = qp.get("error");
      if (oauthErr != null) {
        String desc = Optional.ofNullable(qp.get("error_description")).orElse("");
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(
                HttpStatusCode.BAD_REQUEST, "OAUTH-ERROR",
                "oauth_error: " + oauthErr +" / "+ desc));
      }
      String code = qp.get("code");
      if (code == null || code.isBlank()) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(
                HttpStatusCode.BAD_REQUEST, "CODE-ERROR", "missing code"));
      }

      // 1) 환경값 sanitize + 필수 체크
      String domain      = sanitizeDomain(domainRaw);
      String redirectUri = sanitizeUrl(redirectUriRaw);

      List<String> missing = new ArrayList<>();
      if (domain == null || domain.isBlank()) missing.add("COGNITO_DOMAIN");
      if (clientId == null || clientId.isBlank()) missing.add("COGNITO_CLIENT_ID");
      if (redirectUri == null || redirectUri.isBlank()) missing.add("COGNITO_REDIRECT_URI");
      if (!missing.isEmpty()) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(
                HttpStatusCode.BAD_REQUEST, "MISSING-ENV",
                "Missing env: " + String.join(", ", missing)));
      }

      // 2) 토큰 교환
      long t0 = System.nanoTime();
      Tokens tokens = exchangeAuthCode(domain, clientId, clientSecret, redirectUri, code);

      // 3) id_token/sub 가드 (id_token 없으면 access_token에서 시도)
      String sub = (tokens.idToken() != null && !tokens.idToken().isBlank())
          ? JwtUtils.getSub(tokens.idToken())
          : JwtUtils.getSubFromAccess(tokens.accessToken());
      if (sub == null || sub.isBlank()) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(
                HttpStatusCode.INTERNAL_SERVER_ERROR, "JWT-ERROR",
                "subject claim not found in id/access token"));
      }

      // 4) refresh_token 가드
      if (tokens.refreshToken() == null || tokens.refreshToken().isBlank()) {
        // 필요한 경우 offline_access 추가 안내
        return GatewayResponsesV2.toGateway(GatewayHttpResponse.jsonError(
            HttpStatusCode.INTERNAL_SERVER_ERROR, "JWT-ERROR",
            "refresh_token not issued (check 'offline_access' scope)"));
      }

      // 5) TTL 파싱
      int refreshTtlSec = Integer.parseInt(
          Optional.ofNullable(System.getenv(AuthConstants.REFRESH_TTL_SEC))
              .orElse(AuthConstants.DEFAULT_REFRESH_TTL_SEC));

      // 6) sub check & 세션 생성
      long t1 = System.nanoTime();
      String sessionId = UUID.randomUUID().toString();
      SessionDto session
          = sessionStore.create(sub, sessionId, tokens.refreshToken(), refreshTtlSec);
      long t2 = System.nanoTime();

      log.info("timings: token={}ms, ddb={}ms", (t1 - t0) / 1_000_000, (t2 - t1) / 1_000_000);

      // 7) 리다이렉트 & 쿠키
      List<String> setCookies = new ArrayList<>();

      setCookies.add(CookieUtils.buildCookie(
          AuthConstants.SESSION_ID, session.getSessionId(),
          session.sessionTtlSec(), cookieDomain, true));

      GatewayHttpResponse gatewayResponse = GatewayHttpResponse.redirect(
              (redirectAfter != null ? redirectAfter : redirectUri), 303)
          .withCookies(setCookies);
      context.getLogger().log(
          "gatewayResponse : "+GatewayHttpResponse.toJson(gatewayResponse));
      return GatewayResponsesV2.toGateway(gatewayResponse);
    } catch (Exception e) {
      log.error("AuthCallback error", e);
      String msg = (e.getMessage() != null) ? e.getMessage() : e.getClass().getSimpleName();
      return GatewayResponsesV2.toGateway(GatewayHttpResponse.jsonError(
          HttpStatusCode.BAD_REQUEST, "AUTH-ERROR", msg));
    }
  }

  private Tokens exchangeAuthCode(String domain, String clientId, String clientSecret, String redirectUri, String code) throws Exception {
    // 안전한 URI 구성
    URI tokenUri = (TOKEN_URI != null) ? TOKEN_URI : CognitoHttpClients.tokenUri(domain);

    // host 로깅 제거 -> 콜드 스타트의 원인
    // x-www-form-urlencoded 인코딩
    String encCode     = CookieUtils.urlEnc(code);
    String encRedirect = CookieUtils.urlEnc(redirectUri);
    String encClientId = CookieUtils.urlEnc(clientId);

    String form = new StringBuilder()
        .append("grant_type=authorization_code")
        .append("&code=").append(encCode)
        .append("&redirect_uri=").append(encRedirect)
        .append("&client_id=").append(encClientId)
        .toString();

    HttpRequest.Builder rb = HttpRequest.newBuilder(tokenUri)
        .timeout(Duration.ofSeconds(5))
        .header(AuthConstants.CONTENT_TYPE, AuthConstants.APPLICATION_X_WWW_FORM_URLENCODED);

    // confidential(=secret 존재) → Basic 헤더만 사용. body에 client_secret 넣지 않음.
    String auth = buildBasicIfHasSecret(clientId, clientSecret);
    if (auth != null) rb.header(AuthConstants.AUTHORIZATION, auth);

    HttpRequest req = rb.POST(HttpRequest.BodyPublishers.ofString(form, StandardCharsets.UTF_8)).build();

    log.info("req method={}, uri={}, content-type={}",
        req.method(), req.uri(), req.headers().firstValue("Content-Type").orElse(""));

    HttpResponse<String> res = COGNITO.send(req, HttpResponse.BodyHandlers.ofString());
    int sc = res.statusCode();
    String body = res.body();

    if (sc != 200) {
      log.warn("token exchange failed: status={}, body={}", sc, body);
      throw new IllegalStateException("token exchange failed: " + sc);
    }

    JSONObject json = new JSONObject(body);
    return new Tokens(
        json.getString(AuthConstants.ACCESS_TOKEN),
        json.optString(AuthConstants.ID_TOKEN, null),
        json.optString(AuthConstants.REFRESH_TOKEN, null),
        json.optInt(AuthConstants.EXPIRES_IN, 3600)
    );
  }

  /** 도메인 문자열 정규화: trim + 제로폭/따옴표 제거 */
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

  /** URL 문자열 정규화: trim + 제로폭/따옴표 제거 */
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

  private static void warmUpCognito() {
    if (OIDC_CONFIG == null) return;
    HttpRequest warmup = HttpRequest.newBuilder(OIDC_CONFIG)
        .timeout(Duration.ofMillis(400))
        .GET()
        .build();
    COGNITO.sendAsync(
        warmup, HttpResponse.BodyHandlers.discarding()); // fire-and-forget
  }

  private String buildBasicIfHasSecret(String clientId, String clientSecret) {
    if (clientSecret == null || clientSecret.isBlank()) return null;
    return AuthConstants.BASIC + Base64.getEncoder()
        .encodeToString((clientId + ":" + clientSecret).getBytes(StandardCharsets.UTF_8));
  }
}

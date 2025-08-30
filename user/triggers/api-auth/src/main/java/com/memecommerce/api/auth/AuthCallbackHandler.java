package com.memecommerce.api.auth;

import static com.memecommerce.common.http.HttpClients.COGNITO;
import static com.memecommerce.common.http.HttpClients.tokenUri;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.api.auth.dto.Tokens;
import com.memecommerce.api.auth.utils.AuthConstants;
import com.memecommerce.common.http.HttpClients;
import com.memecommerce.common.response.ApiResponses;
import com.memecommerce.common.sessions.entity.SessionDto;
import com.memecommerce.common.sessions.factory.SessionFactory;
import com.memecommerce.common.sessions.service.SessionServiceV1;
import com.memecommerce.common.utils.CookieUtils;
import com.memecommerce.common.utils.JwtUtils;
import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;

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
      = System.getenv(AuthConstants.COOKIE_DOMAIN);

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
    }catch (Exception e){
      ApiResponses.badRequest(e.getMessage());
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
        return ApiResponses.badRequest("oauth_error: " + oauthErr + (desc.isBlank() ? "" : " - " + desc));
      }
      String code = qp.get("code");
      if (code == null || code.isBlank()) {
        return ApiResponses.badRequest("missing code");
      }

      context.getLogger().log("event : "+event);

      // 1) 환경값 sanitize + 필수 체크
      String domain      = sanitizeDomain(domainRaw);
      String redirectUri = sanitizeUrl(redirectUriRaw);

      List<String> missing = new ArrayList<>();
      if (domain == null || domain.isBlank())       missing.add("COGNITO_DOMAIN");
      if (clientId == null || clientId.isBlank())   missing.add("COGNITO_CLIENT_ID");
      if (redirectUri == null || redirectUri.isBlank()) missing.add("COGNITO_REDIRECT_URI");
      if (!missing.isEmpty()) {
        return ApiResponses.serverErrorWithDetails(
            AuthConstants.CONTENT_TYPE, AuthConstants.APPLICATION_JSON,
            "Missing env: " + String.join(", ", missing));
      }

      // 2) 토큰 교환
      long t0 = System.nanoTime();
      Tokens tokens = exchangeAuthCode(domain, clientId, clientSecret, redirectUri, code);

      // 3) id_token/sub 가드 (id_token 없으면 access_token에서 시도)
      String sub = null;
      if (tokens.idToken() != null && !tokens.idToken().isBlank()) {
        sub = JwtUtils.getSub(tokens.idToken());
      } else {
        sub = JwtUtils.getSubFromAccess(tokens.accessToken());
      }
      if (sub == null || sub.isBlank()) {
        return ApiResponses.serverErrorWithDetails(
            AuthConstants.CONTENT_TYPE, AuthConstants.APPLICATION_JSON,
            "subject claim not found in id/access token");
      }

      // 4) refresh_token 가드
      if (tokens.refreshToken() == null || tokens.refreshToken().isBlank()) {
        // 필요한 경우 offline_access 추가 안내
        return ApiResponses.serverError("refresh_token not issued (check 'offline_access' scope)");
      }

      // 5) TTL 파싱
      int refreshTtlSec = Integer.parseInt(
          Optional.ofNullable(System.getenv(AuthConstants.REFRESH_TTL_SEC))
              .orElse(AuthConstants.DEFAULT_REFRESH_TTL_SEC));

      // 6) sub check & 세션 생성
      long t1 = System.nanoTime();
      log.debug("derived sub={}", sub);
      SessionDto session = sessionStore.create(sub, tokens.refreshToken(), refreshTtlSec);

      // cold start 로깅 추가
      long t2 = System.nanoTime();
      log.info("timings: token={}ms, ddb={}ms",
          (t1-t0)/1_000_000, (t2-t1)/1_000_000);

      // 7) 리다이렉트 & 쿠키
      List<String> setCookies = new ArrayList<>();
      setCookies.add(CookieUtils.buildCookie(
          AuthConstants.SESSION_ID, session.getSessionId(), session.sessionTtlSec(), cookieDomain, /*secure*/ true));

      return ApiResponses.redirect302(
          (redirectAfter != null ? redirectAfter : redirectUri),
          setCookies
      );

    } catch (Exception e) {
      log.error("AuthCallback error", e);
      String msg = (e.getMessage() != null) ? e.getMessage() : e.getClass().getSimpleName();
      return ApiResponses.serverErrorWithDetails(AuthConstants.CONTENT_TYPE, AuthConstants.APPLICATION_JSON, msg);
    }
  }

  private Tokens exchangeAuthCode(String domain, String clientId, String clientSecret, String redirectUri, String code) throws Exception {
    // 안전한 URI 구성
    URI tokenUri = (TOKEN_URI != null) ? TOKEN_URI : HttpClients.tokenUri(domain);

    // DNS 선확인 (UnresolvedAddressException 원인 조기 탐지)
    String host = tokenUri.getHost();
    try {
      InetAddress[] ips = InetAddress.getAllByName(host);
      String list = java.util.Arrays.stream(ips).map(InetAddress::getHostAddress).reduce((a,b) -> a + "," + b).orElse("");
      log.info("DNS resolved IPs={}", list);
    } catch (Exception dnsEx) {
      log.error("DNS resolve failed for host='{}'", host, dnsEx);
      throw new IllegalStateException("DNS resolve failed: " + dnsEx.getClass().getSimpleName());
    }

    // x-www-form-urlencoded 인코딩
    String encCode     = CookieUtils.urlEnc(code);
    String encRedirect = CookieUtils.urlEnc(redirectUri);
    String encClientId = CookieUtils.urlEnc(clientId);

    // confidential(=secret 존재) → Basic 헤더만 사용. body에 client_secret 넣지 않음.
    StringBuilder form = new StringBuilder()
        .append("grant_type=authorization_code")
        .append("&code=").append(encCode)
        .append("&redirect_uri=").append(encRedirect)
        .append("&client_id=").append(encClientId);

    HttpRequest.Builder rb = HttpRequest.newBuilder(tokenUri)
        .timeout(Duration.ofSeconds(10))
        .header(AuthConstants.CONTENT_TYPE, AuthConstants.APPLICATION_X_WWW_FORM_URLENCODED);

    boolean hasSecret = (clientSecret != null && !clientSecret.isBlank());
    if (hasSecret) {
      String basic = Base64.getEncoder().encodeToString((clientId + ":" + clientSecret).getBytes(StandardCharsets.UTF_8));
      rb.header(AuthConstants.AUTHORIZATION, AuthConstants.BASIC + basic);
    } // public+PKCE일 때는 여기에서 code_verifier 추가가 필요(현재 시나리오: confidential)

    HttpRequest req = HttpRequest.newBuilder(tokenUri)
        .timeout(Duration.ofSeconds(5))  // 요청 타임아웃은 Request에 걸기
        .header(AuthConstants.CONTENT_TYPE, AuthConstants.APPLICATION_X_WWW_FORM_URLENCODED)
        .header(AuthConstants.AUTHORIZATION, buildBasicIfHasSecret(clientId, clientSecret))
        .POST(HttpRequest.BodyPublishers.ofString(form.toString(), StandardCharsets.UTF_8))
        .build();

    // 요청 최종 확인 (민감헤더 제외)
    log.info("req method={}, uri={}, content-type={}", req.method(), req.uri(),
        req.headers().firstValue("Content-Type").orElse(""));

    HttpResponse<String> res;
    try {
      res = COGNITO.send(req, HttpResponse.BodyHandlers.ofString());
    } catch (Exception e) {
      log.error("HTTP call to {} failed", req.uri(), e);
      throw e;
    }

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

  private static int strlen(String s) { return s == null ? 0 : s.length(); }

  private static String mask(String s) {
    if (s == null || s.isBlank()) return String.valueOf(s);
    int n = s.length(), keep = Math.min(8, n);
    String head = s.substring(0, keep);
    String tail = s.substring(Math.max(n - keep, 0));
    return head + "..." + tail + "(len=" + n + ")";
  }

  private static void warmUpCognito() {
    if (OIDC_CONFIG == null) return;
    HttpRequest warmup = HttpRequest.newBuilder(OIDC_CONFIG)
        .timeout(Duration.ofMillis(400))
        .GET()
        .build();
    COGNITO.sendAsync(warmup, HttpResponse.BodyHandlers.discarding()); // fire-and-forget
  }

  private String buildBasicIfHasSecret(String clientId, String clientSecret) {
    if (clientSecret == null || clientSecret.isBlank()) return null;
    return AuthConstants.BASIC + Base64.getEncoder()
        .encodeToString((clientId + ":" + clientSecret).getBytes(StandardCharsets.UTF_8));
  }
}

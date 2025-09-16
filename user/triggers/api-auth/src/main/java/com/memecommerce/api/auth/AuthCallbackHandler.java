package com.memecommerce.api.auth;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import org.json.JSONObject;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;

public class AuthCallbackHandler implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final String COGNITO_DOMAIN   = mustEnv("AUTH_COGNITO_DOMAIN");
  private static final String CLIENT_ID        = mustEnv("AUTH_CLIENT_ID");
  private static final String CLIENT_SECRET    = System.getenv("AUTH_CLIENT_SECRET"); // 없을 수도 있음
  private static final String REDIRECT_URI_RAW = mustEnv("AUTH_REDIRECT_URI");       // 반드시 ‘미인코딩’ 원본 문자열
  private static final String PKCE_VERIFIER    = System.getenv("AUTH_PKCE_VERIFIER");// PKCE 사용하는 경우에만

  private static final String TOKEN_ENDPOINT   = "https://" + COGNITO_DOMAIN + "/oauth2/token";

  private static final HttpClient HTTP = HttpClient.newBuilder()
      .connectTimeout(Duration.ofMillis(1000))
      .version(HttpClient.Version.HTTP_1_1)
      .build();

  static {
    logInfo("AuthCallback primed: domain={} tokenUri={} redirectUri(raw)={}",
        "https://" + COGNITO_DOMAIN, TOKEN_ENDPOINT, REDIRECT_URI_RAW);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    try {
      // 1) code 수신
      String code = Optional.ofNullable(event.getQueryStringParameters())
          .map(m -> m.get("code")).orElse(null);
      if (code == null || code.isBlank()) {
        return badRequest(jsonErr("AUTH-ERROR", "missing authorization code"));
      }

      logInfo("code(masked)={} redirect_uri(raw)={} client_id(masked)={}",
          mask(code, 4, 4), REDIRECT_URI_RAW, mask(CLIENT_ID, 4, 4));

      // 2) 토큰 교환
      ExchangeResult ex = exchangeAuthCode(code);
      if (!ex.ok) {
        logWarn("token exchange failed: status={} body={}", ex.status, ex.bodyPreview);
        return badRequest(jsonErr("AUTH-ERROR",
            "Cognito token request failed: " + ex.status + " body=" + ex.bodyPreview));
      }

      // 3) (예시) 세션 쿠키 설정 — 필요 시 수정
      String setCookie = buildCookie(
          "session_id",
          UUID.randomUUID().toString(),
          ".dev.baegobiseu.com", // 공유가 필요 없으면 정확한 도메인으로 좁혀도 됨
          86400,
          true,  // HttpOnly
          true,  // Secure
          "None",// SameSite
          "/"
      );

      Map<String, String> headers = new HashMap<>();
      headers.put("Content-Type", "application/json; charset=utf-8");
      headers.put("Set-Cookie", setCookie);

      JSONObject ok = new JSONObject().put("ok", true).put("message", "authenticated");
      return APIGatewayV2HTTPResponse.builder()
          .withStatusCode(200)
          .withHeaders(headers)
          .withBody(ok.toString())
          .build();

    } catch (Exception e) {
      logError("AuthCallback error", e);
      return serverError(jsonErr("AUTH-ERROR", "internal error"));
    }
  }

  // ===== 토큰 교환 핵심 로직 =====
  private ExchangeResult exchangeAuthCode(String code) {
    try {
      // (중요) 원본 값만 1회 인코딩
      String form = buildForm(
          "grant_type", "authorization_code",
          "code", code,
          "redirect_uri", REDIRECT_URI_RAW,
          // public+PKCE 인 경우에만 포함
          (isBlank(CLIENT_SECRET) && notBlank(PKCE_VERIFIER)) ? "code_verifier" : null,
          (isBlank(CLIENT_SECRET) && notBlank(PKCE_VERIFIER)) ? PKCE_VERIFIER : null
      );

      HttpRequest.Builder b = HttpRequest.newBuilder()
          .uri(URI.create(TOKEN_ENDPOINT))
          .timeout(Duration.ofMillis(4000))
          .header("Content-Type", "application/x-www-form-urlencoded")
          .header("Accept", "application/json")
          .POST(HttpRequest.BodyPublishers.ofString(form));

      // confidential client이면 Basic Auth (헤더) 사용, 바디에 client_id/secret 중복 금지
      if (notBlank(CLIENT_SECRET)) {
        String basic = Base64.getEncoder()
            .encodeToString((CLIENT_ID + ":" + CLIENT_SECRET).getBytes(StandardCharsets.UTF_8));
        b.header("Authorization", "Basic " + basic);
      } else {
        // public client라면 바디에 client_id 추가 (PKCE를 권장)
        form = form + "&client_id=" + enc(CLIENT_ID);
        b.POST(HttpRequest.BodyPublishers.ofString(form));
      }

      HttpRequest req = b.build();
      HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
      int sc = res.statusCode();
      String body = res.body();

      if (sc / 100 != 2) {
        return ExchangeResult.fail(sc, truncate(body, 300));
      }

      JSONObject json = new JSONObject(body);
      String accessToken = json.optString("access_token", null);
      if (accessToken == null || accessToken.isBlank()) {
        return ExchangeResult.fail(sc, truncate(body, 300));
      }
      // 필요 시 id_token, refresh_token도 json.optString(...)으로

      return ExchangeResult.ok(sc);

    } catch (Exception e) {
      logError("token exchange threw", e);
      return ExchangeResult.fail(599, e.getClass().getSimpleName());
    }
  }

  // ===== 유틸 =====
  private static String buildForm(String... kvs) {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < kvs.length; i += 2) {
      String k = kvs[i];
      String v = (i + 1 < kvs.length) ? kvs[i + 1] : null;
      if (k == null || v == null) continue; // null은 스킵
      if (sb.length() > 0) sb.append('&');
      sb.append(enc(k)).append('=').append(enc(v)); // 여기서 ‘한 번만’ 인코딩
    }
    return sb.toString();
  }

  private static String enc(String s) {
    return URLEncoder.encode(s, StandardCharsets.UTF_8);
  }

  private static String buildCookie(
      String name, String value, String domain, int maxAge,
      boolean httpOnly, boolean secure, String sameSite, String path
  ) {
    StringBuilder sb = new StringBuilder();
    sb.append(name).append('=').append(value);
    if (path != null) sb.append("; Path=").append(path);
    if (domain != null) sb.append("; Domain=").append(domain);
    if (maxAge > 0) sb.append("; Max-Age=").append(maxAge);
    if (secure) sb.append("; Secure");
    if (httpOnly) sb.append("; HttpOnly");
    if (sameSite != null) sb.append("; SameSite=").append(sameSite);
    return sb.toString();
  }

  private static String jsonErr(String code, String message) {
    return new JSONObject().put("ok", false).put("error", code).put("message", message).toString();
  }

  private static String mustEnv(String k) {
    String v = System.getenv(k);
    if (v == null) throw new IllegalStateException("Missing env: " + k);
    // 제로폭/따옴표 정리 (로그/설정 실수 방지)
    return v.trim()
        .replace("\u200B", "").replace("\u200C", "").replace("\u200D", "").replace("\uFEFF", "")
        .replace("\"", "");
  }

  private static boolean isBlank(String s) { return s == null || s.isBlank(); }
  private static boolean notBlank(String s) { return !isBlank(s); }

  private static String mask(String s, int head, int tail) {
    if (s == null) return null;
    if (s.length() <= head + tail) return "***";
    return s.substring(0, head) + "***" + s.substring(s.length() - tail);
  }

  private static String truncate(String s, int max) {
    if (s == null) return null;
    return s.length() > max ? s.substring(0, max) + "…" : s;
  }

  private static void logInfo(String fmt, Object... args) { System.out.println("[INFO] " + String.format(Locale.ROOT, fmt, args)); }
  private static void logWarn(String fmt, Object... args) { System.out.println("[WARN] " + String.format(Locale.ROOT, fmt, args)); }
  private static void logError(String msg, Throwable t) { System.err.println("[ERROR] " + msg + " : " + t); }

  private static APIGatewayV2HTTPResponse badRequest(String body) {
    return APIGatewayV2HTTPResponse.builder()
        .withStatusCode(400)
        .withHeaders(Map.of("Content-Type", "application/json; charset=utf-8"))
        .withBody(body)
        .build();
  }

  private static APIGatewayV2HTTPResponse serverError(String body) {
    return APIGatewayV2HTTPResponse.builder()
        .withStatusCode(500)
        .withHeaders(Map.of("Content-Type", "application/json; charset=utf-8"))
        .withBody(body)
        .build();
  }

  // 교환 결과
  private static class ExchangeResult {
    final boolean ok;
    final int status;
    final String bodyPreview;

    private ExchangeResult(boolean ok, int status, String bodyPreview) {
      this.ok = ok; this.status = status; this.bodyPreview = bodyPreview;
    }
    static ExchangeResult ok(int status) { return new ExchangeResult(true, status, null); }
    static ExchangeResult fail(int status, String bodyPreview) { return new ExchangeResult(false, status, bodyPreview); }
  }
}

package com.memecommerce.common.warmup.cognito;

import com.memecommerce.common.warmup.utils.HttpTextResponse;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.http.HttpExecuteRequest;
import software.amazon.awssdk.http.HttpExecuteResponse;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.SdkHttpFullRequest;
import software.amazon.awssdk.http.SdkHttpMethod;
import software.amazon.awssdk.http.apache.ApacheHttpClient;

@Slf4j
public final class CognitoHttpClients {
  private CognitoHttpClients() {}

  // Cognito를 재사용하기 위한 Client 추가
  public static final SdkHttpClient COGNITO =
      ApacheHttpClient.builder()
          .connectionTimeout(Duration.ofMillis(300))
          .socketTimeout(Duration.ofMillis(1500))
          .maxConnections(64)
          .tcpKeepAlive(true)
          .build();

  // 기존 sendForm(URI, String)은 그대로 두고, 오버로드를 하나 추가
  public static HttpTextResponse sendForm(URI uri, String body, String authHeader) throws IOException {
    SdkHttpFullRequest.Builder rb = SdkHttpFullRequest.builder()
        .method(SdkHttpMethod.POST)
        .uri(uri)
        .putHeader("Content-Type", "application/x-www-form-urlencoded")
        .putHeader("Accept", "application/json")
        .contentStreamProvider(() -> new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)));

    if (authHeader != null && !authHeader.isBlank()) {
      rb.putHeader("Authorization", authHeader);
    }

    SdkHttpFullRequest request = rb.build();

    byte[] payload = body.getBytes(StandardCharsets.UTF_8);

    // 요청 로그 (DEBUG에서만, 민감값 마스킹)
    if (log.isDebugEnabled()) {
      log.debug("[cognito] request: method=POST uri={} headers={} bodyKeys={} bodySize={}B bodyPreview={}",
          uri,
          redactHeadersForLog(request.headers()),
          formKeys(body),
          payload.length,
          previewForm(body, 256)
      );
    }

    long startNs = System.nanoTime();
    HttpExecuteResponse execRes = COGNITO.prepareRequest(
        HttpExecuteRequest.builder().request(request).build()
    ).call();
    long durMs = (System.nanoTime() - startNs) / 1_000_000;

    int status = execRes.httpResponse().statusCode();
    Map<String, List<String>> headers = execRes.httpResponse().headers();

    String text = "";
    int bodyLen = 0;
    if (execRes.responseBody().isPresent()) {
      try (InputStream is = execRes.responseBody().get()) {
        byte[] bytes = is.readAllBytes();
        bodyLen = bytes.length;
        text = new String(bytes, StandardCharsets.UTF_8);
      }
    }

    // 응답 로그 (DEBUG에서만, 본문은 길이와 짧은 미리보기만)
    if (log.isDebugEnabled()) {
      log.debug("[cognito] response: status={} duration={}ms headers={} bodySize={}B bodyPreview={}",
          status, durMs, headers, bodyLen, previewJson(text, 512));
    }

    return new HttpTextResponse(status, text, headers);
  }


  public static String normalizeDomain(String raw) {
    if (raw == null) return null;
    String t = raw.trim()
        .replace("\u200B", "")
        .replace("\u200C", "")
        .replace("\u200D", "")
        .replace("\uFEFF", "")
        .replace("\"", "");
    if (t.endsWith("/")) t = t.substring(0, t.length() - 1);
    if (!t.startsWith(CognitoConstants.HTTPS)
        && !t.startsWith(CognitoConstants.HTTP)) t = CognitoConstants.HTTPS + t;
    return t;
  }

  // 로그인, 로그 아웃에 자주 사용할 것으로 예상 되는 도메인도 초기화 하는 것이 좋음.
  public static URI tokenUri(String domain) {
    String base = normalizeDomain(domain);
    return URI.create(base + CognitoConstants.OAUTH2_TOKEN);
  }

  public static URI revokeUri(String domain) {
    String base = normalizeDomain(domain);
    return URI.create(base + CognitoConstants.OAUTH2_REVOKE);
  }

  public static URI authorizeUri(String domain) {
    String base = normalizeDomain(domain);
    return URI.create(base + CognitoConstants.OAUTH2_AUTHORIZE);
  }

  public static URI wellKnownOidc(String domain) {
    String base = normalizeDomain(domain);
    return URI.create(base + CognitoConstants.OIDC_WELL_KNOWN);
  }

  private static Map<String, List<String>> redactHeadersForLog(Map<String, List<String>> in) {
    if (in == null || in.isEmpty()) return Collections.emptyMap();
    Map<String, List<String>> out = new LinkedHashMap<>();
    in.forEach((k, v) -> {
      if ("authorization".equalsIgnoreCase(k)) {
        out.put(k, List.of(maskAuth(v)));
      } else {
        out.put(k, v);
      }
    });
    return out;
  }

  private static String maskAuth(List<String> v) {
    if (v == null || v.isEmpty()) return "<empty>";
    String s = v.get(0);
    // "Basic xxxxx" -> "Basic ****"
    int sp = s.indexOf(' ');
    return (sp > 0) ? s.substring(0, sp) + " ****" : "****";
  }

  /** 폼 바디 키 목록만 보여줌 (민감값 무노출) */
  private static String formKeys(String form) {
    if (form == null || form.isBlank()) return "[]";
    String[] parts = form.split("&");
    List<String> keys = new ArrayList<>(parts.length);
    for (String p : parts) {
      int i = p.indexOf('=');
      keys.add(i > 0 ? p.substring(0, i) : p);
    }
    return keys.toString();
  }

  /** 폼 바디 일부 미리보기(민감 키는 마스킹) */
  private static String previewForm(String form, int max) {
    if (form == null) return "";
    String redacted = redactForm(form);
    if (redacted.length() > max) return redacted.substring(0, max) + "...";
    return redacted;
  }

  private static String redactForm(String form) {
    // 민감 키: client_secret, code, code_verifier, refresh_token
    String[] parts = form.split("&");
    StringBuilder sb = new StringBuilder(form.length());
    for (int i = 0; i < parts.length; i++) {
      String p = parts[i];
      int eq = p.indexOf('=');
      String k = (eq > 0) ? p.substring(0, eq) : p;
      String v = (eq > 0) ? p.substring(eq + 1) : "";
      if (isSensitiveKey(k)) v = "****";
      if (i > 0) sb.append('&');
      sb.append(k);
      if (eq > 0) sb.append('=').append(v);
    }
    return sb.toString();
  }

  private static boolean isSensitiveKey(String k) {
    if (k == null) return false;
    String lk = k.toLowerCase(Locale.ROOT);
    return lk.equals("client_secret") || lk.equals("code") || lk.equals("code_verifier")
        || lk.equals("refresh_token") || lk.equals("password");
  }

  /** JSON 본문 미리보기(줄바꿈 압축 + 길이 제한) */
  private static String previewJson(String s, int max) {
    if (s == null) return "";
    String compact = s.replace("\r", "").replace("\n", " ");
    if (compact.length() > max) return compact.substring(0, max) + "...";
    return compact;
  }
}

// file: common/src/main/java/com/memecommerce/common/warmup/cognito/CognitoHttpClients.java
package com.memecommerce.common.warmup.cognito;

import com.memecommerce.common.warmup.utils.HttpTextResponse;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.http.HttpExecuteRequest;
import software.amazon.awssdk.http.HttpExecuteResponse;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.SdkHttpFullRequest;
import software.amazon.awssdk.http.SdkHttpMethod;
import software.amazon.awssdk.http.apache.ApacheHttpClient;

public final class CognitoHttpClients {
  private CognitoHttpClients() {}

  // 재사용 가능한 Apache 기반 SdkHttpClient (HTTP/1.1 keep-alive)
  public static final SdkHttpClient COGNITO =
      ApacheHttpClient.builder()
          .connectionTimeout(Duration.ofMillis(800))
          .socketTimeout(Duration.ofMillis(3500))
          .maxConnections(64)
          .tcpKeepAlive(true)
          .build();

  /** x-www-form-urlencoded POST (Authorization 헤더는 선택) */
  public static HttpTextResponse sendForm(URI uri, String body, String authHeader) throws IOException {
    byte[] bytes = body.getBytes(StandardCharsets.UTF_8);

    SdkHttpFullRequest.Builder rb = SdkHttpFullRequest.builder()
        .method(SdkHttpMethod.POST)
        .uri(uri)
        .putHeader("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
        .putHeader("Accept", "application/json");

    if (authHeader != null && !authHeader.isBlank()) {
      rb.putHeader("Authorization", authHeader);
    }

    SdkHttpFullRequest request = rb.build();
    HttpExecuteRequest execReq = HttpExecuteRequest.builder()
        .request(request)
        .contentStreamProvider(() -> new ByteArrayInputStream(bytes))
        .build();

    HttpExecuteResponse execRes = COGNITO.prepareRequest(execReq).call();

    int status = execRes.httpResponse().statusCode();
    String text = "";
    if (execRes.responseBody().isPresent()) {
      try (var is = execRes.responseBody().get()) {
        text = new String(is.readAllBytes(), StandardCharsets.UTF_8);
      }
    }
    Map<String, List<String>> headers = execRes.httpResponse().headers();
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
    if (!t.startsWith(CognitoConstants.HTTPS) && !t.startsWith(CognitoConstants.HTTP)) {
      t = CognitoConstants.HTTPS + t;
    }
    return t;
  }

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
}

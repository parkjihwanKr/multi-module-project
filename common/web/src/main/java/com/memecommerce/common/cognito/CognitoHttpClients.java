package com.memecommerce.common.cognito;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

public final class CognitoHttpClients {
  private CognitoHttpClients() {}

  // Cognito를 재사용하기 위한 Client 추가
  public static final HttpClient COGNITO = HttpClient.newBuilder()
      .version(HttpClient.Version.HTTP_2)
      .connectTimeout(Duration.ofMillis(300))
      .followRedirects(HttpClient.Redirect.NORMAL)
      .build();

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

  public static void warmUp(HttpClient client, List<URI> uris) {
    if (client == null || uris == null || uris.isEmpty()) return;
    for (URI u : uris) {
      try {
        var builder = HttpRequest.newBuilder(u)
            .timeout(Duration.ofMillis(400));
        var req = builder.GET().build();
        client.sendAsync(req, HttpResponse.BodyHandlers.discarding());
      } catch (Throwable ignore) {}
    }
  }
}

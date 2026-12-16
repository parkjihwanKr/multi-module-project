package com.memecommerce.platform.aws.cognito;

import com.memecommerce.common.api.exception.GlobalCustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.http.HttpExecuteRequest;
import software.amazon.awssdk.http.HttpExecuteResponse;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.SdkHttpFullRequest;
import software.amazon.awssdk.http.SdkHttpMethod;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;

public final class CognitoHttpClients {

  private static final Base64.Encoder B64 = Base64.getEncoder();

  private CognitoHttpClients() {
    throw new GlobalCustomException(GlobalExceptionCode.PLATFORM_CONFIGURATION_ERROR, "유틸리티 클래스는 생성할 수 없습니다.");
  }

  public static final SdkHttpClient COGNITO =
      UrlConnectionHttpClient.builder()
          .connectionTimeout(Duration.ofMillis(300))
          .socketTimeout(Duration.ofMillis(1200))
          .build();

  public static void warmupTouch(URI uri) {
    if (uri == null) {
      return;
    }

    try {
      SdkHttpFullRequest head = SdkHttpFullRequest.builder()
          .method(SdkHttpMethod.HEAD)
          .uri(uri)
          .putHeader(
              HttpHeaderConstants.HEADER_CONNECTION,
              HttpHeaderConstants.VALUE_KEEP_ALIVE)
          .build();

      COGNITO.prepareRequest(HttpExecuteRequest.builder().request(head).build()).call();
    } catch (Exception e) {
      try {
        SdkHttpFullRequest get = SdkHttpFullRequest.builder()
            .method(SdkHttpMethod.GET)
            .uri(uri)
            .putHeader(
                HttpHeaderConstants.HEADER_ACCEPT,
                HttpHeaderConstants.VALUE_APPLICATION_JSON)
            .putHeader(
                HttpHeaderConstants.HEADER_CONNECTION,
                HttpHeaderConstants.VALUE_KEEP_ALIVE)
            .build();

        COGNITO.prepareRequest(HttpExecuteRequest.builder().request(get).build()).call();
      } catch (Exception ignore) {
        // swallow
      }
    }
  }

  public static HttpTextResponse sendForm(URI uri, String body, String authHeader) throws IOException {
    byte[] bytes = body.getBytes(StandardCharsets.UTF_8);

    SdkHttpFullRequest.Builder rb = SdkHttpFullRequest.builder()
        .method(SdkHttpMethod.POST)
        .uri(uri)
        .putHeader(
            HttpHeaderConstants.HEADER_CONTENT_TYPE,
            HttpHeaderConstants.VALUE_FORM_URLENCODED_UTF8)
        .putHeader(
            HttpHeaderConstants.HEADER_ACCEPT,
            HttpHeaderConstants.VALUE_APPLICATION_JSON)
        .putHeader(
            HttpHeaderConstants.HEADER_ACCEPT_ENCODING,
            HttpHeaderConstants.VALUE_GZIP)
        .putHeader(
            HttpHeaderConstants.HEADER_CONNECTION,
            HttpHeaderConstants.VALUE_KEEP_ALIVE)
        .putHeader(
            HttpHeaderConstants.HEADER_CONTENT_LENGTH,
            Integer.toString(bytes.length));

    if (!isBlank(authHeader)) {
      rb.putHeader(HttpHeaderConstants.HEADER_AUTHORIZATION, authHeader);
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
    if (raw == null) {
      return null;
    }

    String t = raw.trim()
        .replace("\u200B", "")
        .replace("\u200C", "")
        .replace("\u200D", "")
        .replace("\uFEFF", "")
        .replace("\"", "");

    if (t.endsWith("/")) {
      t = t.substring(0, t.length() - 1);
    }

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

  public static String basicAuthorization(String clientId, String clientSecret) {
    if (isBlank(clientId) || isBlank(clientSecret)) {
      return null;
    }

    String raw = clientId + ":" + clientSecret;
    return HttpHeaderConstants.AUTH_BASIC_PREFIX
        + B64.encodeToString(raw.getBytes(StandardCharsets.UTF_8));
  }

  public static String authorizationCodeForm(String code, String redirectUri) {
    return "grant_type=authorization_code"
        + "&code=" + url(code)
        + "&redirect_uri=" + url(redirectUri);
  }

  public static String appendClientId(String form, String clientId) {
    if (isBlank(clientId)) {
      return form;
    }
    return form + "&client_id=" + url(clientId);
  }

  private static String url(String value) {
    return URLEncoder.encode(value, StandardCharsets.UTF_8);
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }
}
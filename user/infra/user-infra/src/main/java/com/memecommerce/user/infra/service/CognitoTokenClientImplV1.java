package com.memecommerce.user.infra.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.user.infra.cognito.CognitoTokenClient;
import com.memecommerce.user.infra.cognito.TokenBundle;
import com.memecommerce.user.infra.constants.AuthConstants;
import com.memecommerce.user.port.usecase.cognito.request.CognitoRefreshRequest;
import com.memecommerce.user.port.usecase.cognito.request.CognitoRevokeRequest;
import com.memecommerce.user.port.usecase.cognito.request.CognitoTokenRequest;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CognitoTokenClientImplV1 implements CognitoTokenClient {

  private final ObjectMapper OM;
  private final HttpClient httpClient;
  private static final Base64.Encoder B64 = Base64.getEncoder();
  private static final AtomicBoolean WARMED_UP = new AtomicBoolean(false);
  @Override
  public TokenBundle exchangeAuthCode(CognitoTokenRequest request) {
    // 1) application/x-www-form-urlencoded body
    String form = createForm(request.getClientId(), request.getRedirectUri());

    // 2) Authorization header or client_id in form
    String authorization = null;
    if (!isBlank(request.getClientSecret())) {
      authorization = AuthConstants.BASIC + " " + B64.encodeToString(
          (request.getClientId() + ":" + request.getClientSecret()).getBytes(StandardCharsets.UTF_8));
    } else {
      form += "&client_id=" + url(request.getClientId());
    }

    try {
      HttpRequest.Builder rb = HttpRequest.newBuilder()
          .uri(URI.create(request.getTokenEndpoint()))
          .timeout(Duration.ofSeconds(10))
          .header("Content-Type", "application/x-www-form-urlencoded")
          .header("Accept", "application/json")
          .POST(HttpRequest.BodyPublishers.ofString(form));

      if (authorization != null) {
        rb.header("Authorization", authorization);
      }

      HttpResponse<String> res = httpClient.send(rb.build(), HttpResponse.BodyHandlers.ofString());
      int sc = res.statusCode();
      String body = res.body();

      if (sc / 100 != 2) {
        throw new IOException("Cognito token endpoint returned " + sc + " :: " + preview(body));
      }

      JsonNode root = OM.readTree(body);

      String access = optText(root, AuthConstants.ACCESS_TOKEN);
      if (isBlank(access)) {
        throw new IOException("token exchange failed: no access_token");
      }

      String refresh = optText(root, AuthConstants.REFRESH_TOKEN);
      String idToken = optText(root, AuthConstants.ID_TOKEN);
      int expiresIn = root.path(AuthConstants.EXPIRES_IN).asInt(3600);

      return TokenBundle.of(access, refresh, idToken, expiresIn);

    } catch (Exception e) {
      // infra 레벨 예외: 상위(AuthServiceImplV1)에서 user-facing 메시지로 변환
      throw new RuntimeException("exchangeAuthCode failed", e);
    }
  }

  @Override
  public TokenBundle refresh(CognitoRefreshRequest request) {
    String form = createRefreshTokenForm(request.getRefreshToken());

    String authorization = buildBasicAuthorization(
        request.getClientId(),
        request.getClientSecret()
    );

    if (authorization == null) {
      form = appendClientId(form, request.getClientId());
    }

    try {
      HttpRequest.Builder rb = HttpRequest.newBuilder()
          .uri(URI.create(request.getTokenEndpoint()))
          .timeout(Duration.ofSeconds(10))
          .header("Content-Type", "application/x-www-form-urlencoded")
          .header("Accept", "application/json")
          .POST(HttpRequest.BodyPublishers.ofString(form));

      if (authorization != null) {
        rb.header("Authorization", authorization);
      }

      HttpResponse<String> res =
          httpClient.send(rb.build(), HttpResponse.BodyHandlers.ofString());

      int sc = res.statusCode();
      String body = res.body();

      if (sc / 100 != 2) {
        throw new IOException("Cognito refresh endpoint returned " + sc + " :: " + preview(body));
      }

      JsonNode root = OM.readTree(body);

      String access = optText(root, AuthConstants.ACCESS_TOKEN);
      String refresh = optText(root, AuthConstants.REFRESH_TOKEN);
      String idToken = optText(root, AuthConstants.ID_TOKEN);
      int expiresIn = root.path(AuthConstants.EXPIRES_IN).asInt(3600);

      return TokenBundle.of(access, refresh, idToken, expiresIn);
    } catch (Exception e) {
      throw new RuntimeException("refresh failed", e);
    }
  }

  @Override
  public void revoke(CognitoRevokeRequest request) {
    // 1) 필수 변수 상수화
    final String revokeEndPoint = request.getRevokeEndpoint();
    final String refreshToken = request.getRefreshToken();
    final String clientId = request.getClientId();
    final String clientSecret = request.getClientSecret();

    // 2) revokeForm 생성
    String form = createRevokeForm(refreshToken);

    String authorization = buildBasicAuthorization(clientId, clientSecret);
    if (authorization == null) {
      form = appendClientId(form, clientId);
    }

    // 3) Cognito revoke 호출 : refreshToken invalidation
    try {
      HttpRequest.Builder rb = HttpRequest.newBuilder()
          .uri(URI.create(revokeEndPoint))
          .timeout(Duration.ofSeconds(10))
          .header("Content-Type", "application/x-www-form-urlencoded")
          .header("Accept", "application/json")
          .POST(HttpRequest.BodyPublishers.ofString(form));

      if (authorization != null)
        rb.header("Authorization", authorization);

      // 4) Cognito revoke resp 구성
      HttpResponse<String> res = httpClient.send(rb.build(), HttpResponse.BodyHandlers.ofString());
      int sc = res.statusCode();
      String body = res.body();

      if (sc / 100 != 2) {
        throw new IOException("Cognito revoke endpoint returned " + sc + " :: " + preview(body));
      }
    } catch (Exception e) {
      throw new RuntimeException("revoke failed", e);
    }
  }

  @Override
  public void warmup(URI oidcConfigUri) {
    if (oidcConfigUri == null) return;
    if (!WARMED_UP.compareAndSet(false, true)) return;

    try {
      // 1) URI/HTTP path warm
      HttpRequest req = HttpRequest.newBuilder()
          .uri(oidcConfigUri)
          .timeout(Duration.ofSeconds(2))
          .header("Accept", "application/json")
          .GET()
          .build();

      HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());

      // 2) Jackson path warm (파싱까지 한번 태워두면 이후 readTree 비용이 줄어드는 편)
      String body = res.body();
      if (body != null && !body.isBlank()) {
        try {
          OM.readTree(body);
        } catch (Exception ignore) {
          // warmup 이므로 무시
        }
      }

    } catch (Exception ignore) {
      // warmup 이므로 무시
    }
  }

  private static String url(String v) {
    return URLEncoder.encode(v, StandardCharsets.UTF_8);
  }

  private static String optText(JsonNode node, String field) {
    JsonNode v = node.get(field);
    return (v == null || v.isNull()) ? null : v.asText(null);
  }

  private static boolean isBlank(String v) {
    return v == null || v.isBlank();
  }

  private static String preview(String body) {
    if (body == null) return "null";
    String b = body.replace("\n", " ").replace("\r", " ");
    return b.substring(0, Math.min(300, b.length()));
  }

  private String createForm(String code, String redirectUri){
    return "grant_type=authorization_code"
        + "&code=" + url(code)
        + "&redirect_uri=" + url(redirectUri);
  }

  private static String createRefreshTokenForm(String refreshToken) {
    return "grant_type=refresh_token"
        + "&refresh_token=" + url(refreshToken);
  }

  private static String createRevokeForm(String refreshToken) {
    return "token=" + url(refreshToken);
  }

  private static String appendClientId(String form, String clientId) {
    if (isBlank(clientId)) {
      return form;
    }
    return form + "&client_id=" + url(clientId);
  }

  private static String buildBasicAuthorization(String clientId, String clientSecret) {
    if (isBlank(clientId) || isBlank(clientSecret)) {
      return null;
    }
    return AuthConstants.BASIC + " "
        + B64.encodeToString((clientId + ":" + clientSecret).getBytes(StandardCharsets.UTF_8));
  }
}
package com.memecommerce.user.auth.infra.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.user.auth.infra.constants.AuthConstants;
import com.memecommerce.user.auth.infra.usecase.command.CognitoRefreshCommand;
import com.memecommerce.user.auth.infra.usecase.command.CognitoRevokeCommand;
import com.memecommerce.user.auth.infra.usecase.command.CognitoTokenCommand;
import com.memecommerce.user.auth.infra.usecase.result.TokenBundle;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CognitoTokenClientImplV1 {

  private static final Base64.Encoder B64 = Base64.getEncoder();

  private final ObjectMapper OM;
  private final HttpClient httpClient;

  public TokenBundle exchangeAuthCode(CognitoTokenCommand command) {
    String form = createForm(command.getCode(), command.getRedirectUri());

    String authorization = null;
    if (!isBlank(command.getClientSecret())) {
      authorization =
          AuthConstants.BASIC
              + " "
              + B64.encodeToString(
                  (command.getClientId() + ":" + command.getClientSecret())
                      .getBytes(StandardCharsets.UTF_8));
    } else {
      form += "&client_id=" + url(command.getClientId());
    }

    try {
      HttpRequest.Builder rb =
          HttpRequest.newBuilder()
              .uri(URI.create(command.getTokenEndpoint()))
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
        throw new IllegalStateException(
            "Cognito token endpoint returned " + sc + " :: " + preview(body));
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
    } catch (IllegalStateException e) {
      throw e;
    } catch (Exception e) {
      throw new RuntimeException("exchangeAuthCode failed", e);
    }
  }

  public TokenBundle refresh(CognitoRefreshCommand command) {
    String form = createRefreshTokenForm(command.getRefreshToken());
    String authorization = buildBasicAuthorization(command.getClientId(), command.getClientSecret());

    if (authorization == null) {
      form = appendClientId(form, command.getClientId());
    }

    try {
      HttpRequest.Builder rb =
          HttpRequest.newBuilder()
              .uri(URI.create(command.getTokenEndpoint()))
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

  public void revoke(CognitoRevokeCommand command) {
    final String revokeEndPoint = command.getRevokeEndpoint();
    final String refreshToken = command.getRefreshToken();
    final String clientId = command.getClientId();
    final String clientSecret = command.getClientSecret();

    String form = createRevokeForm(refreshToken);
    String authorization = buildBasicAuthorization(clientId, clientSecret);
    if (authorization == null) {
      form = appendClientId(form, clientId);
    }

    try {
      HttpRequest.Builder rb =
          HttpRequest.newBuilder()
              .uri(URI.create(revokeEndPoint))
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
        throw new IOException("Cognito revoke endpoint returned " + sc + " :: " + preview(body));
      }
    } catch (Exception e) {
      throw new RuntimeException("revoke failed", e);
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
    if (body == null) {
      return "null";
    }
    String b = body.replace("\n", " ").replace("\r", " ");
    return b.substring(0, Math.min(300, b.length()));
  }

  private String createForm(String code, String redirectUri) {
    return "grant_type=authorization_code"
        + "&code=" + url(code)
        + "&redirect_uri=" + url(redirectUri);
  }

  private static String createRefreshTokenForm(String refreshToken) {
    return "grant_type=refresh_token" + "&refresh_token=" + url(refreshToken);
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
    return AuthConstants.BASIC
        + " "
        + B64.encodeToString((clientId + ":" + clientSecret).getBytes(StandardCharsets.UTF_8));
  }
}

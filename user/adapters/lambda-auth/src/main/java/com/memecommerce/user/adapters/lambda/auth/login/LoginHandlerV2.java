package com.memecommerce.user.adapters.lambda.auth.login;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.GatewayHttpResponse;
import com.memecommerce.platform.lambda.http.response.GatewayResponsesV2;
import com.memecommerce.user.adapters.lambda.auth.constants.AuthLambdaConstants.Http;
import com.memecommerce.user.adapters.lambda.auth.constants.AuthLambdaConstants.Idp;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;

/*
 * Lambda name : login-adapters-${DeployEnv}
 * Route Path  : GET /v1/auth/login
 */
@Slf4j
public final class LoginHandlerV2
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  // 테스트 v2
  private static final SecureRandom SECURE_RANDOM = new SecureRandom();

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      log.info(
          "lambda qualifier version={}", context == null ? null : context.getFunctionVersion());

      Map<String, String> queryParams =
          Optional.ofNullable(event)
              .map(APIGatewayV2HTTPEvent::getQueryStringParameters)
              .orElse(Map.of());

      String redirectUrl = buildHostedUiAuthorizeUrl(queryParams);
      GatewayHttpResponse response =
          GatewayHttpResponse.redirect(redirectUrl, Http.REDIRECT_STATUS)
              .withHeader(noStoreHeaders());
      return GatewayResponsesV2.toGateway(response);
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (IllegalArgumentException exception) {
      log.warn("Login invalid request: {}", exception.getMessage());
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      log.error("Login server error", exception);
      return ApiErrorResponses.unexpected(exception, startedAtNanos);
    }
  }

  private static String buildHostedUiAuthorizeUrl(Map<String, String> queryParams) {
    String cognitoDomain = requireEnv("COGNITO_DOMAIN");
    String clientId = requireEnv("COGNITO_CLIENT_ID");
    String redirectUri = requireEnv("REDIRECT_URI");
    String scope = getenvOr("COGNITO_AUTH_SCOPE", Http.DEFAULT_SCOPE);
    String provider = queryParams.getOrDefault("provider", "kakao");

    Map<String, String> authorizeParams = new LinkedHashMap<>();
    authorizeParams.put("response_type", "code");
    authorizeParams.put("client_id", clientId);
    authorizeParams.put("redirect_uri", redirectUri);
    authorizeParams.put("scope", scope);
    authorizeParams.put("state", state());
    authorizeParams.put("identity_provider", identityProvider(provider));

    return normalizeDomain(cognitoDomain) + "/oauth2/authorize?" + query(authorizeParams);
  }

  private static String identityProvider(String provider) {
    String normalized = provider == null ? "" : provider.trim().toLowerCase();
    return switch (normalized) {
      case "", "kakao" -> getenvOr("COGNITO_KAKAO_IDP", Idp.DEFAULT_KAKAO);
      default -> provider;
    };
  }

  private static String query(Map<String, String> params) {
    StringBuilder builder = new StringBuilder();
    for (Map.Entry<String, String> entry : params.entrySet()) {
      if (!builder.isEmpty()) {
        builder.append('&');
      }
      builder.append(encode(entry.getKey())).append('=').append(encode(entry.getValue()));
    }
    return builder.toString();
  }

  private static String encode(String value) {
    return URLEncoder.encode(value, StandardCharsets.UTF_8);
  }

  private static String state() {
    byte[] bytes = new byte[8];
    SECURE_RANDOM.nextBytes(bytes);
    return HexFormat.of().formatHex(bytes);
  }

  private static String normalizeDomain(String value) {
    String trimmed = value.trim().replaceAll("/+$", "");
    if (trimmed.startsWith("https://") || trimmed.startsWith("http://")) {
      return trimmed;
    }
    return "https://" + trimmed;
  }

  private static String requireEnv(String key) {
    String value = System.getenv(key);
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(key + " is required");
    }
    return value.trim();
  }

  private static String getenvOr(String key, String fallback) {
    String value = System.getenv(key);
    return value == null || value.isBlank() ? fallback : value.trim();
  }

  private static Map<String, String> noStoreHeaders() {
    return Map.of(
        "Pragma", "no-cache",
        "Cache-Control", "no-store");
  }
}

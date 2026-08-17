package com.memecommerce.platform.lambda.http.response;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.platform.json.JsonMapperFactory;
import java.util.HashMap;
import java.util.Map;

/**
 * Lambda HTTP 응답 정책/헤더/타이밍/JSON 직렬화를 공통으로 구성한다.
 *
 * 주의:
 * - GatewayHttpResponse는 순수 status/header/body/cookies 모델만 담당한다.
 * - JSON 직렬화, CORS, Server-Timing, API 응답 정책은 이 클래스가 담당한다.
 */
public final class WebResponses {

  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();

  private WebResponses() {}

  private static String env(String key, String defaultValue) {
    String value = System.getenv(key);
    return value == null || value.isBlank() ? defaultValue : value;
  }

  public static GatewayHttpResponse ok(Object payload, long startedAtNanos, String requestId) {
    GatewayHttpResponse response = json(200, payload)
        .withHeader("X-Request-Id", nullToBlank(requestId));

    return withCommonHeaders(response, startedAtNanos);
  }

  public static GatewayHttpResponse created(Object payload, long startedAtNanos, String requestId) {
    GatewayHttpResponse response = json(201, payload)
        .withHeader("X-Request-Id", nullToBlank(requestId));

    return withCommonHeaders(response, startedAtNanos);
  }

  public static GatewayHttpResponse accepted(Object payload, long startedAtNanos, String requestId) {
    GatewayHttpResponse response = json(202, payload)
        .withHeader("X-Request-Id", nullToBlank(requestId));

    return withCommonHeaders(response, startedAtNanos);
  }

  public static GatewayHttpResponse noContent(long startedAtNanos, String requestId) {
    GatewayHttpResponse response = GatewayHttpResponse.of(204, Map.of(), "")
        .withHeader("X-Request-Id", nullToBlank(requestId));

    return withCommonHeaders(response, startedAtNanos);
  }

  /**
   * 기존 noContents 호출부 호환용.
   */
  public static GatewayHttpResponse noContents(long startedAtNanos, String requestId) {
    return noContent(startedAtNanos, requestId);
  }

  public static GatewayHttpResponse badRequest(
      String code,
      String message,
      long startedAtNanos
  ) {
    return error(400, code, message, startedAtNanos);
  }

  public static GatewayHttpResponse unauthorized(
      String code,
      String message,
      long startedAtNanos
  ) {
    return error(401, code, message, startedAtNanos);
  }

  public static GatewayHttpResponse forbidden(
      String code,
      String message,
      long startedAtNanos
  ) {
    return error(403, code, message, startedAtNanos);
  }

  public static GatewayHttpResponse notFound(
      String code,
      String message,
      long startedAtNanos
  ) {
    return error(404, code, message, startedAtNanos);
  }

  public static GatewayHttpResponse conflict(
      String code,
      String message,
      long startedAtNanos
  ) {
    return error(409, code, message, startedAtNanos);
  }

  public static GatewayHttpResponse serverError(
      String code,
      String message,
      long startedAtNanos
  ) {
    return error(500, code, message, startedAtNanos);
  }

  public static GatewayHttpResponse error(
      int status,
      String code,
      String message,
      long startedAtNanos
  ) {
    Map<String, Object> payload = new HashMap<>();
    payload.put("ok", false);
    payload.put("error", nullToBlank(code));
    payload.put("message", nullToBlank(message));

    GatewayHttpResponse response = json(status, payload);
    return withCommonHeaders(response, startedAtNanos);
  }

  public static GatewayHttpResponse redirect(String location, int status) {
    Map<String, String> headers = new HashMap<>();
    headers.put("Location", nullToBlank(location));
    headers.put("Cache-Control", "no-store");

    return GatewayHttpResponse.of(status, headers, "");
  }

  public static GatewayHttpResponse jsonRedirect(
      String location,
      int status,
      Object payload,
      long startedAtNanos
  ) {
    GatewayHttpResponse response = json(status, payload)
        .withHeader("Location", nullToBlank(location))
        .withHeader("Cache-Control", "no-store");

    return withCommonHeaders(response, startedAtNanos);
  }

  public static GatewayHttpResponse json(int status, Object payload) {
    return jsonString(status, toJson(payload));
  }

  public static GatewayHttpResponse jsonString(int status, String json) {
    Map<String, String> headers = new HashMap<>();
    headers.put("Content-Type", "application/json; charset=utf-8");

    return GatewayHttpResponse.of(status, headers, json == null ? "" : json);
  }

  private static GatewayHttpResponse withCommonHeaders(
      GatewayHttpResponse response,
      long startedAtNanos
  ) {
    long ms = (System.nanoTime() - startedAtNanos) / 1_000_000;

    String origin = env("CORS_ORIGIN", "*");
    String allowCredentials = env("CORS_ALLOW_CREDENTIALS", "false");
    String allowMethods = env("CORS_ALLOW_METHODS", "GET,POST,PUT,DELETE,PATCH,OPTIONS");
    String allowHeaders = env("CORS_ALLOW_HEADERS", "Content-Type,Authorization");

    GatewayHttpResponse corsResponse = response
        .withHeader("Server-Timing", "total;dur=" + ms)
        .withHeader("Timing-Allow-Origin", "*")
        .withHeader("Access-Control-Allow-Origin", origin)
        .withHeader("Access-Control-Allow-Methods", allowMethods)
        .withHeader("Access-Control-Allow-Headers", allowHeaders)
        .withHeader("Access-Control-Expose-Headers", "Server-Timing,X-Request-Id")
        .withHeader("Content-Type", "application/json; charset=utf-8")
        .withHeader("Cache-Control", "no-store, must-revalidate")
        .withHeader("Pragma", "no-cache")
        .withHeader("Expires", "0")
        .withHeader("X-Content-Type-Options", "nosniff");

    if ("true".equalsIgnoreCase(allowCredentials)) {
      corsResponse = corsResponse.withHeader("Access-Control-Allow-Credentials", "true");
    }

    return corsResponse;
  }

  private static String toJson(Object payload) {
    if (payload == null) {
      return "";
    }

    try {
      return OM.writeValueAsString(payload);
    } catch (JsonProcessingException e) {
      return "{\"ok\":false,\"error\":\"JsonError\",\"message\":\"JSON 직렬화에 실패했습니다.\"}";
    }
  }

  private static String nullToBlank(String value) {
    return value == null ? "" : value;
  }
}

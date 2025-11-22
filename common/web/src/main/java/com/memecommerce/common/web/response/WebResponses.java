package com.memecommerce.common.web.response;

import com.memecommerce.common.web.gateway.GatewayHttpResponse;
import java.util.Map;

/**
 * 정책/헤더/타이밍을 공통으로 구성해서 GatewayHttpResponse로 반환.
 * (플랫폼 불가지론: APIGW 타입에 의존하지 않음)
 */
public final class WebResponses {
  private WebResponses() {}

  private static String env(String k, String def) {
    String v = System.getenv(k);
    return (v == null || v.isBlank()) ? def : v;
  }

  private static GatewayHttpResponse withCommonHeaders(GatewayHttpResponse r, long startedAtNanos) {
    long ms = (System.nanoTime() - startedAtNanos) / 1_000_000;
    final String origin      = env("CORS_ORIGIN", "*");
    final String allowMethods= env("CORS_ALLOW_METHODS", "GET,POST,OPTIONS");
    final String allowHeaders= env("CORS_ALLOW_HEADERS", "Content-Type, Authorization");

    return r
        .withHeader("Server-Timing", "total;dur=" + ms)
        .withHeader("Timing-Allow-Origin", "*")
        .withHeader("Access-Control-Allow-Origin", origin)
        .withHeader("Access-Control-Allow-Methods", allowMethods)
        .withHeader("Access-Control-Allow-Headers", allowHeaders)
        .withHeader("Access-Control-Expose-Headers", "Server-Timing, X-Request-Id")
        .withHeader("Content-Type", "application/json; charset=utf-8")
        .withHeader("Cache-Control", "no-store, must-revalidate")
        .withHeader("Pragma", "no-cache")
        .withHeader("Expires", "0")
        .withHeader("X-Content-Type-Options", "nosniff");
  }

  public static GatewayHttpResponse ok(Object payload, long startedAtNanos, String requestId) {
    GatewayHttpResponse r = GatewayHttpResponse.jsonOk(GatewayHttpResponse.toJson(payload))
        .withHeader("X-Request-Id", requestId);
    return withCommonHeaders(r, startedAtNanos);
  }

  public static GatewayHttpResponse noContents(long startedAtNanos, String requestId) {
    GatewayHttpResponse r = GatewayHttpResponse.jsonOk(GatewayHttpResponse.toJson(null))
        .withHeader("X-Request-Id", requestId);
    return withCommonHeaders(r, startedAtNanos);
  }

  public static GatewayHttpResponse error(int status, String code, String msg, long startedAtNanos) {
    GatewayHttpResponse r = GatewayHttpResponse.jsonError(status, code, msg);
    return withCommonHeaders(r, startedAtNanos);
  }
}

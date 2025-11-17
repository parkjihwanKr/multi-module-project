package com.memecommerce.platform.adapters.lambda;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.warmup.gateway.GatewayHttpResponse;

public final class ApiSuccessResponses {
  private ApiSuccessResponses() {}
  public static APIGatewayV2HTTPResponse ok(Object payload, long t0, String requestId) {
    long ms = (System.nanoTime() - t0) / 1_000_000;

    final String origin = System.getenv().getOrDefault("CORS_ORIGIN", "*");
    final String allowMethods = System.getenv().getOrDefault("CORS_ALLOW_METHODS", "GET,POST,OPTIONS");
    final String allowHeaders = System.getenv().getOrDefault("CORS_ALLOW_HEADERS", "Content-Type, Authorization");

    GatewayHttpResponse r = GatewayHttpResponse
        .jsonOk(GatewayHttpResponse.toJson(payload))
        // Observability
        .withHeader("Server-Timing", "total;dur=" + ms)
        .withHeader("X-Request-Id", requestId)
        // CORS
        .withHeader("Access-Control-Allow-Origin", origin)
        .withHeader("Access-Control-Allow-Methods", allowMethods)
        .withHeader("Access-Control-Allow-Headers", allowHeaders)
        .withHeader("Access-Control-Expose-Headers", "Server-Timing, X-Request-Id")
        .withHeader("Timing-Allow-Origin", "*")
        // Content
        .withHeader("Content-Type", "application/json; charset=utf-8")
        // No cache (presign/민감 응답 보호)
        .withHeader("Cache-Control", "no-store, must-revalidate")
        .withHeader("Pragma", "no-cache")
        .withHeader("Expires", "0")
        // Small hardening
        .withHeader("X-Content-Type-Options", "nosniff");

    // 동적 Origin을 쓰는 경우, 프록시 캐시 혼선을 막고 싶다면:
    // r = r.withHeader("Vary", "Origin");

    return GatewayResponsesV2.toGateway(r);
  }

  public static APIGatewayV2HTTPResponse noContents(long t0, String requestId) {
    long ms = (System.nanoTime() - t0) / 1_000_000;

    final String origin = System.getenv().getOrDefault("CORS_ORIGIN", "*");
    final String allowMethods = System.getenv().getOrDefault("CORS_ALLOW_METHODS", "GET,POST,OPTIONS");
    final String allowHeaders = System.getenv().getOrDefault("CORS_ALLOW_HEADERS", "Content-Type, Authorization");

    GatewayHttpResponse r = GatewayHttpResponse
        .jsonOk(GatewayHttpResponse.toJson(null))
        // Observability
        .withHeader("Server-Timing", "total;dur=" + ms)
        .withHeader("X-Request-Id", requestId)
        // CORS
        .withHeader("Access-Control-Allow-Origin", origin)
        .withHeader("Access-Control-Allow-Methods", allowMethods)
        .withHeader("Access-Control-Allow-Headers", allowHeaders)
        .withHeader("Access-Control-Expose-Headers", "Server-Timing, X-Request-Id")
        .withHeader("Timing-Allow-Origin", "*")
        // Content
        .withHeader("Content-Type", "application/json; charset=utf-8")
        // No cache (presign/민감 응답 보호)
        .withHeader("Cache-Control", "no-store, must-revalidate")
        .withHeader("Pragma", "no-cache")
        .withHeader("Expires", "0")
        // Small hardening
        .withHeader("X-Content-Type-Options", "nosniff");
    return GatewayResponsesV2.toGateway(r);
  }
}

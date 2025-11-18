package com.memecommerce.platform.adapters.lambda;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.warmup.gateway.GatewayHttpResponse;
import java.util.Map;

public final class ApiErrorResponses {
  private ApiErrorResponses() {}

  public static APIGatewayV2HTTPResponse badRequest(String code, String msg, long startedAtNanos) {
    return toGatewayWithTiming(
        GatewayHttpResponse.jsonError(400, code, msg), startedAtNanos);
  }

  public static APIGatewayV2HTTPResponse forbidden(String code, String msg, long startedAtNanos) {
    return toGatewayWithTiming(
        GatewayHttpResponse.jsonError(403, code, msg), startedAtNanos);
  }

  public static APIGatewayV2HTTPResponse notFound(String code, String msg, long startedAtNanos) {
    return toGatewayWithTiming(
        GatewayHttpResponse.jsonError(404, code, msg), startedAtNanos);
  }

  public static APIGatewayV2HTTPResponse conflict(String code, String msg, long startedAtNanos){
    return toGatewayWithTiming(
        GatewayHttpResponse.jsonError(409, code, msg), startedAtNanos);
  }

  public static APIGatewayV2HTTPResponse serverError(String code, String msg, long startedAtNanos) {
    return toGatewayWithTiming(
        GatewayHttpResponse.jsonError(500, code, msg), startedAtNanos);
  }

  private static APIGatewayV2HTTPResponse toGatewayWithTiming(GatewayHttpResponse r, long t0) {
    long ms = (System.nanoTime() - t0) / 1_000_000;
    GatewayHttpResponse withHeaders = r.withHeader(Map.of(
        "Server-Timing", "total;dur=" + ms,
        "Timing-Allow-Origin", "*",
        "Content-Type", "application/json; charset=utf-8"
    ));
    return GatewayResponsesV2.toGateway(withHeaders);
  }
}

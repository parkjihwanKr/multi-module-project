package com.memecommerce.platform.adapters.lambda;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.warmup.gateway.GatewayHttpResponse;

public final class ApiSuccessResponses {
  private ApiSuccessResponses() {}
  public static APIGatewayV2HTTPResponse ok(Object payload, long t0) {
    long ms = (System.nanoTime() - t0) / 1_000_000;
    GatewayHttpResponse r = GatewayHttpResponse.jsonOk(
            GatewayHttpResponse.toJson(payload))
        .withHeader("Server-Timing", "total;dur=" + ms)
        .withHeader("Timing-Allow-Origin", "*")
        .withHeader("Content-Type", "application/json; charset=utf-8");
    return GatewayResponsesV2.toGateway(r);
  }
}

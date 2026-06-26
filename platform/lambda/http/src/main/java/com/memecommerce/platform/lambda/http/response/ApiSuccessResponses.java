package com.memecommerce.platform.lambda.http.response;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;

public final class ApiSuccessResponses {
  private ApiSuccessResponses() {}

  public static APIGatewayV2HTTPResponse ok(Object payload, long t0, String requestId) {
    GatewayHttpResponse r = WebResponses.ok(payload, t0, requestId);
    return GatewayResponsesV2.toGateway(r);
  }

  public static APIGatewayV2HTTPResponse noContents(long t0, String requestId) {
    GatewayHttpResponse r = WebResponses.noContents(t0, requestId);
    return GatewayResponsesV2.toGateway(r);
  }
}

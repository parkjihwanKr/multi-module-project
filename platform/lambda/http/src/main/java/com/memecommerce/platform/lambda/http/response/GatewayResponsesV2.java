package com.memecommerce.platform.lambda.http.response;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;

public final class GatewayResponsesV2 {
  private GatewayResponsesV2(){
    throw new AssertionError("No instances");
  }

  public static APIGatewayV2HTTPResponse toGateway(GatewayHttpResponse r) {
    return APIGatewayV2HTTPResponse.builder()
        .withStatusCode(r.status())
        .withHeaders(r.headers())
        .withBody(r.body())
        .withCookies(r.cookies())
        .withIsBase64Encoded(false)
        .build();
  }
}

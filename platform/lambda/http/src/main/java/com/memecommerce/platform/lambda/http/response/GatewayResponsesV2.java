package com.memecommerce.platform.lambda.http.response;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.web.gateway.GatewayHttpResponse;

// ?�장 ?�도 ?�음.
/**
 *  API Gateway ?�환?�는 공통 HTTP API Response 반환
 */
public final class GatewayResponsesV2 {
  private GatewayResponsesV2(){
    // private constructor ?�성 금�?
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

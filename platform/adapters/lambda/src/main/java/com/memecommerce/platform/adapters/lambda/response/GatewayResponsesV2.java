package com.memecommerce.platform.adapters.lambda.response;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.web.gateway.GatewayHttpResponse;

// 확장 의도 없음.
/**
 *  API Gateway 호환되는 공통 HTTP API Response 반환
 */
public final class GatewayResponsesV2 {
  private GatewayResponsesV2(){
    // private constructor 생성 금지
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

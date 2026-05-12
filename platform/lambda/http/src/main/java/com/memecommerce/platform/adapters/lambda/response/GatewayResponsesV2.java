package com.memecommerce.platform.lambda.response;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.web.gateway.GatewayHttpResponse;

// ?•ì¥ ?˜ë„ ?†ìŒ.
/**
 *  API Gateway ?¸í™˜?˜ëŠ” ê³µí†µ HTTP API Response ë°˜í™˜
 */
public final class GatewayResponsesV2 {
  private GatewayResponsesV2(){
    // private constructor ?ì„± ê¸ˆì?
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

package com.memecommerce.platform.lambda.http.response;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.GlobalCustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;

public final class GatewayResponsesV2 {
  private GatewayResponsesV2() {
    throw new GlobalCustomException(GlobalExceptionCode.SERVER_ERROR, "유틸리티 클래스는 생성할 수 없습니다.");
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

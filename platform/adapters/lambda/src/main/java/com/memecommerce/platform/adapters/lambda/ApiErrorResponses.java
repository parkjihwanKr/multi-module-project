package com.memecommerce.platform.adapters.lambda;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.web.gateway.GatewayHttpResponse;
import com.memecommerce.common.web.response.WebResponses;

public final class ApiErrorResponses {
  private ApiErrorResponses() {}

  public static APIGatewayV2HTTPResponse badRequest(String code, String msg, long t0) {
    GatewayHttpResponse r = WebResponses.error(400, code, msg, t0);
    return GatewayResponsesV2.toGateway(r);
  }
  public static APIGatewayV2HTTPResponse forbidden(String code, String msg, long t0) {
    GatewayHttpResponse r = WebResponses.error(403, code, msg, t0);
    return GatewayResponsesV2.toGateway(r);
  }
  public static APIGatewayV2HTTPResponse notFound(String code, String msg, long t0) {
    GatewayHttpResponse r = WebResponses.error(404, code, msg, t0);
    return GatewayResponsesV2.toGateway(r);
  }
  public static APIGatewayV2HTTPResponse conflict(String code, String msg, long t0) {
    GatewayHttpResponse r = WebResponses.error(409, code, msg, t0);
    return GatewayResponsesV2.toGateway(r);
  }
  public static APIGatewayV2HTTPResponse serverError(String code, String msg, long t0) {
    GatewayHttpResponse r = WebResponses.error(500, code, msg, t0);
    return GatewayResponsesV2.toGateway(r);
  }
}

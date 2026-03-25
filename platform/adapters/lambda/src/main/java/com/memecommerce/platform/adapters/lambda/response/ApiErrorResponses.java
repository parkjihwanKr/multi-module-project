package com.memecommerce.platform.adapters.lambda.response;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.web.gateway.GatewayHttpResponse;
import com.memecommerce.common.web.response.WebResponses;
import java.util.Locale;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public final class ApiErrorResponses {
  private ApiErrorResponses() {}

  public static APIGatewayV2HTTPResponse badRequest(String code, String msg, long t0) {
    log.warn("Error code : {} Status : {}, Message : {}",code, 400, msg);
    GatewayHttpResponse r = WebResponses.error(400, toUpperCase(code), msg, t0);
    return GatewayResponsesV2.toGateway(r);
  }
  public static APIGatewayV2HTTPResponse forbidden(String code, String msg, long t0) {
    log.warn("Error code : {} Status : {}, Message : {}",code, 403, msg);
    GatewayHttpResponse r = WebResponses.error(403, toUpperCase(code), msg, t0);
    return GatewayResponsesV2.toGateway(r);
  }
  public static APIGatewayV2HTTPResponse notFound(String code, String msg, long t0) {
    log.warn("Error code : {} Status : {}, Message : {}",code, 404, msg);
    GatewayHttpResponse r = WebResponses.error(404, toUpperCase(code), msg, t0);
    return GatewayResponsesV2.toGateway(r);
  }
  public static APIGatewayV2HTTPResponse notAllowedMethod(String code, String msg, long t0) {
    log.warn("Error code : {} Status : {}, Message : {}",code, 405, msg);
    GatewayHttpResponse r = WebResponses.error(405, toUpperCase(code), msg, t0);
    return GatewayResponsesV2.toGateway(r);
  }
  public static APIGatewayV2HTTPResponse conflict(String code, String msg, long t0) {
    log.warn("Error code : {} Status : {}, Message : {}",code, 409, msg);
    GatewayHttpResponse r = WebResponses.error(409, toUpperCase(code), msg, t0);
    return GatewayResponsesV2.toGateway(r);
  }
  public static APIGatewayV2HTTPResponse serverError(String code, String msg, long t0) {
    log.warn("Error code : {} Status : {}, Message : {}",code, 500, msg);
    GatewayHttpResponse r = WebResponses.error(500, toUpperCase(code), msg, t0);
    return GatewayResponsesV2.toGateway(r);
  }

  public static APIGatewayV2HTTPResponse customError(int status, String code, String msg, long t0) {
    if (status >= 500)
      log.error("Error code : {} Status : {}, Message : {}", code, status, msg);
    else if (status >= 400)
      log.warn("Error code : {} Status : {}, Message : {}", code, status, msg);
    else
      log.info("Error code : {} Status : {}, Message : {}", code, status, msg);
    GatewayHttpResponse r = WebResponses.error(status, toUpperCase(code), msg, t0);
    return GatewayResponsesV2.toGateway(r);
  }

  // 유틸
  private static String toUpperCase(String code){
    return code.toUpperCase(Locale.ROOT);
  }
}

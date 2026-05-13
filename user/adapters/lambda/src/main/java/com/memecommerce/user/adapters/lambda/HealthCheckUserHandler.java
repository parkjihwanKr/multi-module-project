package com.memecommerce.user.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

/**
 * HealthCheckUserHandler
 *
 * - ?�우??경로: GET /health
 * - 목적: ?�용???�메??"?�스 체크(부?�스?�랩)" ?�용 ?�들??
 * - ?�칙:
 *   1) ?��? ?�존???�출 금�?(DB/Redis/?� ?�비??SSM ??
 *   2) ?�존??주입/무거??초기??금�? (콜드 ?��???비용 최소??
 *   3) 빠르�?200 ?�공 ?�답�??��? ?�답 ?�맷 ?��?
 */
/*
 * Lambda name : health-check-user-adapters-${DeployEnv}
 * Route Path  : GET /v1/users/health
 */
@Slf4j
public class HealthCheckUserHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final String SERVICE = "user";

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    ApiGwV2RequestAdapter req = new ApiGwV2RequestAdapter(event);

    try {
      // (?�택) ?�우???�출 ?�인??최소 로그
      String rawPath = safe(event == null ? null : event.getRawPath());
      String method = safe(req.method());
      log.debug("[UserHealth] {} {}", method, rawPath);

      Map<String, Object> body = new LinkedHashMap<>();
      body.put("status", "ok");
      body.put("service", SERVICE);
      body.put("env", getenvOr("DEPLOY_ENV", "dev"));
      body.put("ts", Instant.now().toString());

      StandardResponse<Map<String, Object>> payload = StandardResponse.ok(body);
      return ApiSuccessResponses.ok(
          payload,
          t0,
          context == null ? null : context.getAwsRequestId());
    } catch (Exception e) {
      log.error("user health check error", e);
      return ApiErrorResponses.serverError("SERVER-ERROR", safe(e.getMessage()), t0);
    }
  }

  private static String getenvOr(String key, String def) {
    String value = System.getenv(key);
    return (value == null || value.isBlank()) ? def : value;
  }

  private static String safe(String value) {
    return value == null ? "" : value;
  }
}

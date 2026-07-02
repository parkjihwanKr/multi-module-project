package com.memecommerce.order.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

/**
 * OrderHealthCheckHandler
 * - Lambda func name : health-check-order-adapters
 * - Route Path : GET v1/orders/health
 */
@Slf4j
public class HealthCheckOrderHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final String SERVICE = "order";

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    ApiGwV2RequestAdapter req = new ApiGwV2RequestAdapter(event);

    try {
      String path = safe(req.pathParam("health"));
      String method = safe(req.method());
      log.debug("[OrderHealth] {} {}", method, path);

      Map<String, Object> body = new LinkedHashMap<>();
      body.put("status", "ok");
      body.put("service", SERVICE);
      body.put("env", getenvOr("DEPLOY_ENV", "dev"));
      body.put("ts", Instant.now().toString());

      StandardResponse<Map<String, Object>> payload = StandardResponse.ok(body);
      return ApiSuccessResponses.ok(payload, t0, context == null ? null : context.getAwsRequestId());

    } catch (BusinessException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(),
          de.getMessage(),
          t0);
    } catch (Exception e) {
      log.error("order health check error", e);
      return ApiErrorResponses.serverError("SERVER-ERROR", safe(e.getMessage()), t0);
    }
  }

  private static String getenvOr(String key, String def) {
    String v = System.getenv(key);
    return (v == null || v.isBlank()) ? def : v;
  }

  private static String safe(String v) {
    return v == null ? "" : v;
  }
}

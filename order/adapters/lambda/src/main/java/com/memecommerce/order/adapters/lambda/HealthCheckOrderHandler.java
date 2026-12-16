package com.memecommerce.order.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.contract.response.UseCaseSupport;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

/**
 * OrderHealthCheckHandler - Lambda func name : health-check-order-adapters - Route Path : GET
 * v1/orders/health
 */
@Slf4j
public class HealthCheckOrderHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final String SERVICE = "order";
  private final Clock clock;

  public HealthCheckOrderHandler() {
    this(Clock.systemUTC());
  }

  public HealthCheckOrderHandler(Clock clock) {
    this.clock = java.util.Objects.requireNonNull(clock, "clock");
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      ApiGwV2RequestAdapter req = new ApiGwV2RequestAdapter(event);

      String path = safe(req.pathParam("health"));
      String method = safe(req.method());
      log.debug("[OrderHealth] {} {}", method, path);

      Map<String, Object> body = new LinkedHashMap<>();
      body.put("status", "ok");
      body.put("service", SERVICE);
      body.put("env", getenvOr("DEPLOY_ENV", "dev"));
      body.put("ts", UseCaseSupport.isoInstant(Instant.now(clock)));

      StandardResponse<Map<String, Object>> payload = StandardResponse.ok(body);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, context == null ? null : context.getAwsRequestId());

    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      log.error("order health check error", exception);
      return ApiErrorResponses.unexpected(exception, startedAtNanos);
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

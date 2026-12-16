package com.memecommerce.commerce.catalog.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

/**
 * Commerce catalog health check handler.
 *
 * <p>Route: GET /v1/commerce-catalogs/health
 */
@Slf4j
public class HealthCheckCommerceCatalogHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final String SERVICE = "commerce-catalog";

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();

    try {
      Map<String, Object> body = new LinkedHashMap<>();
      body.put("status", "ok");
      body.put("service", SERVICE);
      body.put("env", getenvOr("DEPLOY_ENV", "dev"));
      body.put("ts", Instant.now().toString());

      StandardResponse<Map<String, Object>> payload = StandardResponse.ok(body);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, context == null ? null : context.getAwsRequestId());
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      log.error("commerce catalog health check error", exception);
      return ApiErrorResponses.unexpected(exception, startedAtNanos);
    }
  }

  private static String getenvOr(String key, String defaultValue) {
    String value = System.getenv(key);
    return (value == null || value.isBlank()) ? defaultValue : value;
  }

  private static String safe(String value) {
    return value == null ? "" : value;
  }
}

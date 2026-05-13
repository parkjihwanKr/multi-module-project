package com.memecommerce.product.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

/**
 * HealthCheckProductHandler
 *
 * - Route Path : GET v1/products/health
 * - 목적: product ?�메??"?�스 체크(bootstrap)" ?�용 ?�들??
 * - ?�칙:
 *   1) ?��? ?�존???�출 금�?(DB/Redis/?� ?�비??SSM ??
 *   2) DI/무거??초기??금�? (cold start 비용 최소??
 *   3) 빠르�?200 OK + ?��? ?�답 ?�맷 ?��?
 */

@Slf4j
public class HealthCheckProductHandler implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final String SERVICE = "product";

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    ApiGwV2RequestAdapter req = new ApiGwV2RequestAdapter(event);

    try {
      // (?�택) ?�우???�출 ?�인???�한 최소 로그
      String path = safe(req.pathParam("health"));
      String method = safe(req.method());
      log.debug("[ProductHealth] {} {}", method, path);

      // payload???�영/모니?�링???�기 ?�게 key ?�렬(LinkedHashMap)
      Map<String, Object> body = new LinkedHashMap<>();
      body.put("status", "ok");
      body.put("service", SERVICE);
      body.put("env", getenvOr("DEPLOY_ENV", "dev"));
      body.put("ts", Instant.now().toString());

      StandardResponse<Map<String, Object>> payload = StandardResponse.ok(body);
      // CheckoutOrderHandler?� ?�일?�게 ?��? Success Response ?�용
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

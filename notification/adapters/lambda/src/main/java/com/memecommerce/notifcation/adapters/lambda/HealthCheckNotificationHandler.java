package com.memecommerce.notifcation.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.platform.adapters.lambda.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.response.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.response.ApiSuccessResponses;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

/**
 * NotificationHealthCheckHandler
 * - Lambda func name : health-check-Notification-adapters
 * - Route Path : GET /v1/notifications/health
 * - 목적: Notification 도메인 "헬스 체크(bootstrap)" 전용 핸들러
 * - 원칙:
 *   1) 외부 의존성 호출 금지(DB/Redis/타 서비스/SSM 등)
 *   2) DI/무거운 초기화 금지 (cold start 비용 최소화)
 *   3) 빠르게 200 OK + 표준 응답 포맷 유지
 */
@Slf4j
public class HealthCheckNotificationHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final String SERVICE = "Notification";

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    ApiGwV2RequestAdapter req = new ApiGwV2RequestAdapter(event);

    try {
      // (선택) 라우팅/호출 확인을 위한 최소 로그
      String path = safe(req.pathParam("health"));
      String method = safe(req.method());
      log.debug("[NotificationHealth] {} {}", method, path);

      // payload는 운영/모니터링이 읽기 쉽게 key 정렬(LinkedHashMap)
      Map<String, Object> body = new LinkedHashMap<>();
      body.put("status", "ok");
      body.put("service", SERVICE);
      body.put("env", getenvOr("DEPLOY_ENV", "dev"));
      body.put("ts", Instant.now().toString());

      StandardResponse<Map<String, Object>> payload = StandardResponse.ok(body);
      // CheckoutNotificationHandler와 동일하게 표준 Success Response 사용
      return ApiSuccessResponses.ok(payload, t0, context == null ? null : context.getAwsRequestId());

    } catch (Exception e) {
      log.error("Notification health check error", e);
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
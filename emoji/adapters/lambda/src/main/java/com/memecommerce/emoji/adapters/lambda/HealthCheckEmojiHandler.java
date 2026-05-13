package com.memecommerce.emoji.adapters.lambda;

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

// Lambda Func name : "health-check-emoji-adapters"
// Route Path : GET /v1/emojis/health
@Slf4j
public class HealthCheckEmojiHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final String SERVICE = "emoji";

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) 응답 처리 시간을 측정하기 위한 시작 시간을 기록한다.
    long t0 = System.nanoTime();

    // 2) API Gateway 요청을 공통 요청 어댑터로 변환한다.
    ApiGwV2RequestAdapter req = new ApiGwV2RequestAdapter(event);

    try {
      // 3) HealthCheck 요청 메서드와 경로를 로그로 남긴다.
      String path = safe(req.pathParam("health"));
      String method = safe(req.method());
      log.debug("[EmojiHealth] {} {}", method, path);

      // 4) HealthCheck 응답 Body를 구성한다.
      Map<String, Object> body = new LinkedHashMap<>();
      body.put("status", "ok");
      body.put("service", SERVICE);
      body.put("env", getenvOr("DEPLOY_ENV", "dev"));
      body.put("ts", Instant.now().toString());

      // 5) HealthCheck 결과를 표준 응답으로 감싸 반환한다.
      StandardResponse<Map<String, Object>> payload = StandardResponse.ok(body);
      return ApiSuccessResponses.ok(payload, t0, context == null ? null : context.getAwsRequestId());
    } catch (Exception e) {
      // 6) HealthCheck 처리 중 발생한 예외를 ServerError 응답으로 변환한다.
      log.error("Emoji health check error", e);
      return ApiErrorResponses.serverError("SERVER-ERROR", safe(e.getMessage()), t0);
    }
  }

  private static String getenvOr(String key, String def) {
    // 1) 환경 변수가 없으면 기본값을 반환한다.
    String v = System.getenv(key);
    return (v == null || v.isBlank()) ? def : v;
  }

  private static String safe(String v) {
    // 1) 문자열 값이 null이면 빈 문자열로 변환한다.
    return v == null ? "" : v;
  }
}
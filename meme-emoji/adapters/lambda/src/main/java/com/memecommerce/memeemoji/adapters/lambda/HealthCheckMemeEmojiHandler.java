package com.memecommerce.memeemoji.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/** GET /v1/meme-emojis/health 전용 헬스 체크 핸들러. */
public class HealthCheckMemeEmojiHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final String SERVICE = "meme-emoji";

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();

    Map<String, Object> body = new LinkedHashMap<>();
    body.put("status", "ok");
    body.put("service", SERVICE);
    body.put("env", getenvOr("DEPLOY_ENV", "dev"));
    body.put("ts", Instant.now().toString());

    return ApiSuccessResponses.ok(
        StandardResponse.ok(body), t0, context == null ? null : context.getAwsRequestId());
  }

  private static String getenvOr(String key, String defaultValue) {
    String value = System.getenv(key);
    return value == null || value.isBlank() ? defaultValue : value;
  }
}

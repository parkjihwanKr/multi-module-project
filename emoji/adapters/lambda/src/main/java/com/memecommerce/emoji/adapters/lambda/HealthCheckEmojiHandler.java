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
    // 1) ?‘ë‹µ ì²˜ë¦¬ ?œê°„??ì¸¡ì •?˜ê¸° ?„í•œ ?œì‘ ?œê°„??ê¸°ë¡?œë‹¤.
    long t0 = System.nanoTime();

    // 2) API Gateway ?”ì²­??ê³µí†µ ?”ì²­ ?´ëŒ‘?°ë¡œ ë³€?˜í•œ??
    ApiGwV2RequestAdapter req = new ApiGwV2RequestAdapter(event);

    try {
      // 3) HealthCheck ?”ì²­ ë©”ì„œ?œì? ê²½ë¡œë¥?ë¡œê·¸ë¡??¨ê¸´??
      String path = safe(req.pathParam("health"));
      String method = safe(req.method());
      log.debug("[EmojiHealth] {} {}", method, path);

      // 4) HealthCheck ?‘ë‹µ Bodyë¥?êµ¬ì„±?œë‹¤.
      Map<String, Object> body = new LinkedHashMap<>();
      body.put("status", "ok");
      body.put("service", SERVICE);
      body.put("env", getenvOr("DEPLOY_ENV", "dev"));
      body.put("ts", Instant.now().toString());

      // 5) HealthCheck ê²°ê³¼ë¥??œì? ?‘ë‹µ?¼ë¡œ ê°ì‹¸ ë°˜í™˜?œë‹¤.
      StandardResponse<Map<String, Object>> payload = StandardResponse.ok(body);
      return ApiSuccessResponses.ok(payload, t0, context == null ? null : context.getAwsRequestId());
    } catch (Exception e) {
      // 6) HealthCheck ì²˜ë¦¬ ì¤?ë°œìƒ???ˆì™¸ë¥?ServerError ?‘ë‹µ?¼ë¡œ ë³€?˜í•œ??
      log.error("Emoji health check error", e);
      return ApiErrorResponses.serverError("SERVER-ERROR", safe(e.getMessage()), t0);
    }
  }

  private static String getenvOr(String key, String def) {
    // 1) ?˜ê²½ ë³€?˜ê? ?†ìœ¼ë©?ê¸°ë³¸ê°’ì„ ë°˜í™˜?œë‹¤.
    String v = System.getenv(key);
    return (v == null || v.isBlank()) ? def : v;
  }

  private static String safe(String v) {
    // 1) ë¬¸ì??ê°’ì´ null?´ë©´ ë¹?ë¬¸ì?´ë¡œ ë³€?˜í•œ??
    return v == null ? "" : v;
  }
}
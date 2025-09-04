package com.memecommerce.api.user.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.GatewayResponsesV2;
import com.memecommerce.common.http.GatewayHttpRequest;
import com.memecommerce.common.http.GatewayHttpResponse;
import com.memecommerce.user.domain.service.UserServiceV1;
import com.memecommerce.user.infra.factory.UserServiceFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class GetMyInfoHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final UserServiceV1 userService = UserServiceFactory.fromEnv();

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    GatewayHttpRequest req = new ApiGwV2RequestAdapter(event); // HTTP API(v2) → 공통 HttpRequest

    try {
      // 1) CORS Preflight
      if ("OPTIONS".equalsIgnoreCase(req.method())) {
        return GatewayResponsesV2.toGateway(GatewayHttpResponse.noContent());
      }

      // 2) 사용자 식별자 추출 (JWT authorizer claims)
      String userId = extractUserId(req);
      if (isBlank(userId)) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(
                401, "Unauthorized", "Missing user identifier in JWT claims.")
        );
      }

      // 3) 유저 조회
      UUID userUUID =  UUID.fromString(userId);
      String dataType = "USER";
      Object myInfo = userService.getUserInfo(userUUID, dataType);
      if (myInfo == null) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(404, "Not Found", "User not found: " + userId)
        );
      }

      // 4) 성공
      Map<String, Object> body = Map.of("ok", true, "data", myInfo);
      return GatewayResponsesV2.toGateway(GatewayHttpResponse.jsonOk(body));

    } catch (Exception e) {
      context.getLogger().log("GetMyInfoV2 error: " + e.getMessage());
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(500, "InternalServerError", "Unexpected error.")
      );
    }
  }

  // ===== Helpers =====

  private static String extractUserId(GatewayHttpRequest req) {
    Map<String, Object> claims = req.claims(); // ApiGwV2RequestAdapter가 JWT.claims 맵으로 변환 filecite 대상
    if (claims == null || claims.isEmpty()) return null;
    return firstNonBlank(
        asString(claims.get("user_id")),
        asString(claims.get("sub")),
        asString(claims.get("cognito:username"))
    );
  }

  private static String firstNonBlank(String... vals) {
    if (vals == null) return null;
    for (String v : vals) if (!isBlank(v)) return v;
    return null;
  }

  private static boolean isBlank(String s) {
    return s == null || s.isBlank();
  }

  private static String asString(Object o) {
    return o == null ? null : String.valueOf(o);
  }

  private static Map<String, String> defaultCors() {
    Map<String, String> h = new HashMap<>();
    h.put("Access-Control-Allow-Origin", "*");
    h.put("Access-Control-Allow-Headers", "Authorization,Content-Type");
    h.put("Access-Control-Allow-Methods", "GET,OPTIONS");
    return h;
  }

  private static Map<String, String> defaultCorsJson() {
    Map<String, String> h = defaultCors();
    h.put("Content-Type", "application/json; charset=utf-8");
    return h;
  }

  private static String toJson(Object o) {
    try {
      return MAPPER.writeValueAsString(o);
    } catch (JsonProcessingException e) {
      // JSON 실패 시 최소 형태
      return "{\"ok\":false,\"error\":\"JsonError\"}";
    }
  }
}

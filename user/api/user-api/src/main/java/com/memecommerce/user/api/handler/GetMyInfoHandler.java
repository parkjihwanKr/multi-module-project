package com.memecommerce.user.api.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.memecommerce.common.aws.AwsClients;
import com.memecommerce.common.warmup.core.WarmupCore;
import com.memecommerce.common.warmup.ddb.WarmupDdb;
import com.memecommerce.common.warmup.gateway.GatewayHttpRequest;
import com.memecommerce.common.warmup.gateway.GatewayHttpResponse;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.GatewayResponsesV2;
import com.memecommerce.user.domain.entity.UserView;
import com.memecommerce.user.domain.service.UserServiceV1;
import com.memecommerce.user.infra.factory.UserServiceFactory;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.http.HttpStatusCode;

@Slf4j
public class GetMyInfoHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final UserServiceV1 userService
      = UserServiceFactory.fromEnv();

  private static final ObjectMapper OM = JsonMapper.builder()
      .serializationInclusion(JsonInclude.Include.NON_NULL)
      .build();

  static {
    try {
      // 1) 경량 URL 예열을 위해
      WarmupCore.base();

      // 2) DDB 커넥션/엔드포인트 예열 (테이블/PK명은 실제 값으로) -> 실제 2.6s~3s 정도 걸림
      String usersTable = System.getenv()
          .getOrDefault("USERS_TABLE", "memecommerce-users");
      if (!usersTable.isBlank()) {
        WarmupDdb.warmup(AwsClients.DDB, usersTable, "sub");
      }

      // 선택: JSON 직렬화기 한 번 돌려 JIT 예열 (매우 경량)
      OM.writeValueAsString(OM.createObjectNode().put("ok", true));

      log.info("GetMyInfoHandler primed: usersTable={}", usersTable);
    } catch (Throwable t) {
      log.warn("GetMyInfoHandler priming failed: {}", t.toString());
    }
  }
  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long entire_t0 = System.nanoTime();
    GatewayHttpRequest req = new ApiGwV2RequestAdapter(event);

    try {
      // 1) CORS Preflight
      if ("OPTIONS".equalsIgnoreCase(req.method())) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.noContentWithCreds());
      }

      // 2) 사용자 식별자 추출 (JWT authorizer claims)
      String sub = extractSub(req);
      if (isBlank(sub)) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(
                401, "Unauthorized",
                "Missing user identifier in JWT claims."));
      }

      // 3) 유저 조회
      long t0 = System.nanoTime();
      UserView myInfo = userService.getUserInfo(sub);
      if (myInfo == null) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(
                HttpStatusCode.NOT_FOUND,
                "USER-ERROR", "User not found: " + sub));
      }
      long t1 = System.nanoTime();
      log.info("timings: ddb read time={}ms", (t1 - t0) / 1_000_000);

      // 4) 성공
      ObjectNode user = OM.createObjectNode();
      user.put("name", myInfo.getName());
      user.put("nickname", myInfo.getNickname());
      user.put("phoneNumber", myInfo.getPhoneNumber());
      user.put("email", myInfo.getEmail());
      user.put("address", myInfo.getAddress());
      user.put("role", myInfo.getRole().getAuthority());
      user.put("sub", myInfo.getSub());
      ObjectNode resp = OM.createObjectNode();
      resp.put("ok", true);
      resp.set("user", user);
      String body = OM.writeValueAsString(resp);

      long entire_t1 = System.nanoTime();
      log.info("timings: entire time={}ms", (entire_t1 - entire_t0) / 1_000_000);

      return GatewayResponsesV2.toGateway(GatewayHttpResponse.jsonOkWithCreds(body));

    } catch (Exception e) {
      log.info("GetMyInfo error: " + e.getMessage());
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(
              500, "SERVER-ERROR", e.getMessage()));
    }
  }

  private static String extractSub(GatewayHttpRequest req) {
    Map<String, Object> claims = req.claims();
    if (claims == null || claims.isEmpty()) return null;
    return claims.get("sub").toString();
  }

  private static boolean isBlank(String s) {
    return s == null || s.isBlank();
  }
}

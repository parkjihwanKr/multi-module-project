package com.memecommerce.user.api.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.memecommerce.common.warmup.gateway.GatewayHttpRequest;
import com.memecommerce.common.warmup.gateway.GatewayHttpResponse;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.GatewayResponsesV2;
import com.memecommerce.user.domain.entity.UserView;
import com.memecommerce.user.domain.service.UserServiceV1;
import com.memecommerce.user.infra.factory.UserServiceFactory;
import com.memecommerce.user.infra.item.UserItem;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.http.HttpStatusCode;

@Slf4j
public class GetMyInfoHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final UserServiceV1 userService
      = UserServiceFactory.fromEnv();

  private static final ObjectMapper OM = JsonMapper.builder()
      .serializationInclusion(JsonInclude.Include.NON_NULL)
      .build();

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    GatewayHttpRequest req = new ApiGwV2RequestAdapter(event);

    log.info("getMyInfo 진입");
    try {
      // 1) CORS Preflight
      log.info("getMyInfo CORS Preflight 진입");
      if ("OPTIONS".equalsIgnoreCase(req.method())) {
        return GatewayResponsesV2.toGateway(GatewayHttpResponse.noContentWithCreds());
      }

      // 2) 사용자 식별자 추출 (JWT authorizer claims)
      String sub = extractSub(req);
      log.info("sub : {}", sub);
      if (isBlank(sub)) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(

                401, "Unauthorized",
                "Missing user identifier in JWT claims."));
      }

      // 로깅 추가
      log.info("UserItem schema: {}",
          TableSchema.fromBean(UserItem.class).attributeNames());
      log.info("UserItem loaded from: {}",
          UserItem.class.getProtectionDomain().getCodeSource().getLocation());

      // 3) 유저 조회
      UserView myInfo = userService.getUserInfo(sub);
      log.info("myInfo : {}", GatewayHttpResponse.toJson(myInfo));
      if (myInfo == null) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(
                HttpStatusCode.NOT_FOUND, "USER-ERROR",
                "User not found: " + sub));
      }

      // 4) 성공
      ObjectNode bodyNode = OM.createObjectNode();
      bodyNode.put("ok", true);
      bodyNode.put("name", myInfo.getName());
      bodyNode.put("phone", myInfo.getPhone());
      bodyNode.put("email", myInfo.getEmail());
      String body = OM.writeValueAsString(bodyNode);

      return GatewayResponsesV2.toGateway(GatewayHttpResponse.jsonOkWithCreds(body));

    } catch (Exception e) {
      context.getLogger().log("GetMyInfo error: " + e.getMessage());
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

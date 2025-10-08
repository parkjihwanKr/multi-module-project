package com.memecommerce.user.api.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.memecommerce.common.aws.AwsClients;
import com.memecommerce.common.warmup.core.WarmupCore;
import com.memecommerce.common.warmup.ddb.WarmupDdb;
import com.memecommerce.common.warmup.gateway.GatewayHttpRequest;
import com.memecommerce.common.warmup.gateway.GatewayHttpResponse;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.GatewayResponsesV2;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.service.UserServiceV1;
import com.memecommerce.user.infra.factory.UserServiceFactory;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class UpdateMyInfoHandler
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

      log.info("UpdateMyInfoHandler primed: usersTable={}", usersTable);
    } catch (Throwable t) {
      log.warn("UpdateMyInfoHandler priming failed: {}", t.toString());
    }
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    try{
      long entire_t0 = System.nanoTime();
      GatewayHttpRequest req = new ApiGwV2RequestAdapter(event);

      Map<String, Object> claims = req.claims();
      log.info("lambda claims : {}", claims);

      String sub = extractSub(req);
      if(userService.exist(sub)) throw new IllegalStateException("not found user");
      var updateUserBody = event.getBody();
      User updatedUser = null;
      // userService.updateInfo(updateUserBody);

      long entire_t1 = System.nanoTime();
      long endTime = (entire_t1-entire_t0)/1000000;
      log.info("entire time : {}", endTime);

      // 전달 받은 유저 정보
      var body = new StringBuilder();
      body.append(updatedUser.getEmail());
      body.append(updatedUser.getName());
      body.append(updatedUser.getSub());
      body.append(updatedUser.getRole());

      return GatewayResponsesV2.toGateway(GatewayHttpResponse.jsonOk(body.toString()));
    }catch (Exception e) {
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(
              500, "SERVER-ERROR", "Server error"));
    }
  }

  private static String extractSub(GatewayHttpRequest req) {
    Map<String, Object> claims = req.claims();
    if (claims == null || claims.isEmpty()) return null;
    return claims.get("sub").toString();
  }
}

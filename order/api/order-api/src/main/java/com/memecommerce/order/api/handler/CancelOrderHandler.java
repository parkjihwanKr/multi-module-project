package com.memecommerce.order.api.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.memecommerce.common.web.gateway.GatewayHttpRequest;
import com.memecommerce.infra.order.factory.OrderServiceFactory;
import com.memecommerce.order.domain.service.OrderServiceV1;
import com.memecommerce.platform.adapters.lambda.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class CancelOrderHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final OrderServiceV1 orderService = OrderServiceFactory.fromEnv();
  private static final ObjectMapper OM = JsonMapper.builder()
      .serializationInclusion(JsonInclude.Include.NON_NULL)
      .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
      .build().registerModule(new JavaTimeModule());
  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context){
    // 1) sub 검증
    long t0 = System.nanoTime();
    var req = new ApiGwV2RequestAdapter(event);
    String sub = extractSub(req);
    if(sub == null || sub.isBlank())
      return ApiErrorResponses.forbidden("UNAUTHORIZED", "권한이 없습니다.", t0);
    try{
      ObjectNode resp = OM.createObjectNode();
    }catch (Exception e) {
      return ApiErrorResponses.serverError("SERVER-ERROR", "서버 에러", t0);
    }
    return null;
  }

  // error fix
  private static String extractSub(GatewayHttpRequest req) {
    Map<String, Object> claims = req.claims();
    if (claims == null || claims.isEmpty()) {
      log.info("claims is null or isEmpty");
      return null;
    }
    Object v = claims.get("sub");
    return v == null ? null : v.toString();
  }
}

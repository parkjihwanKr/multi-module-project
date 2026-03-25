package com.memecommerce.user.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.GlobalCustomException;
import com.memecommerce.common.web.gateway.GatewayHttpResponse;
import com.memecommerce.common.web.jwt.CookieUtils;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.platform.adapters.lambda.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.response.ApiSuccessResponses;
import com.memecommerce.platform.adapters.lambda.response.GatewayResponsesV2;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.user.api.converter.UserApiConverter;
import com.memecommerce.user.api.view.AuthView;
import com.memecommerce.user.api.view.UserView;
import com.memecommerce.user.port.app.AuthApplicationServiceV1;
import com.memecommerce.user.port.usecase.general.request.RefreshRequest;
import com.memecommerce.user.port.usecase.general.response.RefreshResponse;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class RefreshHandlerV2 implements
    RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final AuthApplicationServiceV1 authApplicationService = PlatformWiring.authApplicationService();

  static {
    try {
      authApplicationService.warmup();
    }catch (Exception e) {
      log.error("error : "+e.getMessage());
    }

  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    var request = new ApiGwV2RequestAdapter(event);

    try {
      // 1) RefreshRequest 구성
      String sessionId = CookieUtils.extractCookie(
          request.headers(), "sessionId");
      RefreshRequest refreshRequest = UserApiConverter.toRefreshRequest(sessionId);
      if (sessionId == null)
        throw new RuntimeException("missing sessionId");

      // 2) app 계층 처리
      RefreshResponse refreshResponse = authApplicationService.refresh(refreshRequest);

      // 3) 응답 반환
      AuthView authView = AuthView.fromResp(refreshResponse);
      StandardResponse<AuthView> payload = StandardResponse.ok(authView);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (Exception e) {
      log.error("RefreshHandler error : {}", e.toString());
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(500, "SERVER_ERROR", e.getMessage()));
    }
  }
}

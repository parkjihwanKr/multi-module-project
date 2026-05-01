package com.memecommerce.user.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.web.gateway.GatewayHttpRequest;
import com.memecommerce.common.web.gateway.GatewayHttpResponse;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.platform.adapters.lambda.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.response.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.response.ApiSuccessResponses;
import com.memecommerce.platform.adapters.lambda.response.GatewayResponsesV2;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.user.port.app.UserApplicationServiceV1;
import com.memecommerce.user.port.usecase.general.response.GetUserResponse;
import lombok.extern.slf4j.Slf4j;

@Slf4j
/*
 * Lambda name : get-my-info-adapters-${DeployEnv}
 * Route Path  : GET /v1/users/me
 */
public class GetMyInfoHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final UserApplicationServiceV1 userApplicationService;
  public GetMyInfoHandler(){
    this(PlatformWiring.userApplicationService());
  }
  public GetMyInfoHandler(UserApplicationServiceV1 userApplicationService){
    this.userApplicationService = userApplicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    GatewayHttpRequest req = new ApiGwV2RequestAdapter(event);

    try {
      // 1) CORS Preflight
      if ("OPTIONS".equalsIgnoreCase(req.method())) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.noContentWithCreds());
      }

      // 2) 사용자 식별자 추출 (JWT authorizer claims)
      String sub = AuthClaims.extractSub(req);

      // 3) 유저 조회
      GetUserResponse userResponse = userApplicationService.get(sub);

      // 4) 응답 구성
      StandardResponse<GetUserResponse> payload = StandardResponse.ok(userResponse);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (Exception e) {
      log.info("GetMyInfo error: " + e.getMessage());
      return ApiErrorResponses.serverError(
          GlobalExceptionCode.SERVER_ERROR.getErrorCode(),
          GlobalExceptionCode.SERVER_ERROR.getMessage(), t0);
    }
  }
}

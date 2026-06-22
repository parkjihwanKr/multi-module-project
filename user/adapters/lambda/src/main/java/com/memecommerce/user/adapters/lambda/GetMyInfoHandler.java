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
import com.memecommerce.file.wiring.FileWiring;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.lambda.http.response.GatewayResponsesV2;
import com.memecommerce.user.contract.app.UserApplicationServiceV1;
import com.memecommerce.user.contract.usecase.response.GetUserResponse;
import com.memecommerce.user.wiring.UserWiring;
import lombok.extern.slf4j.Slf4j;

@Slf4j
/*
 * Lambda name : get-my-info-adapters-${DeployEnv}
 * Route Path  : GET /v1/users/me
 */
// 테스트
public class GetMyInfoHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final UserApplicationServiceV1 userApplicationService;

  public GetMyInfoHandler() {
    this(UserWiring.applicationService(FileWiring.useOutboundPort()));
  }

  public GetMyInfoHandler(UserApplicationServiceV1 userApplicationService) {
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
      if (sub == null || sub.isBlank()) {
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(), t0);
      }

      // 3) 유저 조회
      GetUserResponse userResponse = userApplicationService.get(sub);

      // 4) 응답 구성
      StandardResponse<GetUserResponse> payload = StandardResponse.ok(userResponse);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (IllegalArgumentException e) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", e.getMessage(), t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError("SERVER-ERROR", e.getMessage(), t0);
    }
  }
}

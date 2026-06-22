package com.memecommerce.user.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.web.gateway.GatewayHttpRequest;
import com.memecommerce.common.web.gateway.GatewayHttpResponse;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.lambda.http.response.GatewayResponsesV2;
import com.memecommerce.user.contract.app.GetMyInfoApplicationServiceV1;
import com.memecommerce.user.contract.usecase.response.GetUserResponse;
import com.memecommerce.user.wiring.getmyinfo.GetMyInfoWiring;
import lombok.extern.slf4j.Slf4j;

/*
 * Lambda name : get-my-info-adapters-${DeployEnv}
 * Route Path  : GET /v1/users/me
 */
@Slf4j
public class GetMyInfoHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final GetMyInfoApplicationServiceV1 applicationService;

  public GetMyInfoHandler() {
    this(GetMyInfoWiring.applicationService());
  }

  public GetMyInfoHandler(GetMyInfoApplicationServiceV1 applicationService) {
    this.applicationService = applicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    GatewayHttpRequest request = new ApiGwV2RequestAdapter(event);
    log.info("[GetMyInfo] request adapted. elapsedMs={}", elapsedMillis(startedAtNanos));
    try {
      if ("OPTIONS".equalsIgnoreCase(request.method())) {
        return GatewayResponsesV2.toGateway(GatewayHttpResponse.noContentWithCreds());
      }

      String sub = AuthClaims.extractSub(request);
      if (sub == null || sub.isBlank()) {
        return ApiErrorResponses.forbidden(
            ErrorCode.FORBIDDEN.getCode(),
            "일치하는 sub 데이터가 없습니다.", startedAtNanos);
      }

      log.info("[GetMyInfo] authentication completed. elapsedMs={}",
          elapsedMillis(startedAtNanos));
      GetUserResponse userResponse = applicationService.get(sub);
      log.info("[GetMyInfo] application service completed. elapsedMs={}",
          elapsedMillis(startedAtNanos));
      StandardResponse<GetUserResponse> payload = StandardResponse.ok(userResponse);
      return ApiSuccessResponses.ok(payload, startedAtNanos, context.getAwsRequestId());
    } catch (IllegalArgumentException e) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", e.getMessage(), startedAtNanos);
    } catch (Exception e) {
      return ApiErrorResponses.serverError("SERVER-ERROR", e.getMessage(), startedAtNanos);
    }
  }

  private static long elapsedMillis(long startedAtNanos) {
    return (System.nanoTime() - startedAtNanos) / 1_000_000;
  }
}

package com.memecommerce.meme.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.meme.port.app.MemeApplicationServiceV1;
import com.memecommerce.meme.port.usecase.response.GetMemeResponse;
import com.memecommerce.meme.wiring.MemeWiring;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : get-meme-adapters-${DeployEnv}
// Route Path :  GET /v1/memes/{id}
@Slf4j
public class GetMemeHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final MemeApplicationServiceV1 applicationService;

  public GetMemeHandler() {
    this(MemeWiring.applicationService());
  }

  public GetMemeHandler(MemeApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      // 1) 시간 측정
      var httpRequest = new ApiGwV2RequestAdapter(event);

      // 2) Route Path memeId 추출
      String memeId = GatewayRequestParams.requirePathParam(httpRequest, "id");

      // 3) app 모듈 요청
      GetMemeResponse response = applicationService.get(memeId);

      // 4) 최종 응답
      StandardResponse<GetMemeResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, (context == null ? null : context.getAwsRequestId()));
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      log.error("failed to get meme list", exception);
      return ApiErrorResponses.serverError(
          "INTERNAL_SERVER_ERROR", "밈 목록 조회 오류가 발생하였습니다.", startedAtNanos);
    }
  }
}

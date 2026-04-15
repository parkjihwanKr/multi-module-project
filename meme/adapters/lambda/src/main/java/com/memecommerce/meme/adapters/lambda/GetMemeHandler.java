package com.memecommerce.meme.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.meme.port.app.MemeApplicationServiceV1;
import com.memecommerce.meme.port.usecase.response.GetMemeResponse;
import com.memecommerce.platform.adapters.lambda.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.request.GatewayRequestParams;
import com.memecommerce.platform.adapters.lambda.response.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : get-meme-adapters-${DeployEnv}
// Route Path :  GET /v1/memes/{id}
@Slf4j
public class GetMemeHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  // 일관성을 위해, QueryService 의존성을 끊고 ApplicationService로 이동
  private final MemeApplicationServiceV1 memeApplicationService;

  public GetMemeHandler() {
    this(PlatformWiring.memeApplicationService());
  }

  public GetMemeHandler(MemeApplicationServiceV1 memeApplicationService){
    this.memeApplicationService = Objects.requireNonNull(memeApplicationService);
  }
  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context){
    // 1) 시간 측정
    var httpRequest = new ApiGwV2RequestAdapter(event);
    long t0 = System.nanoTime();
    try {
      // 2) Route Path memeId 추출
      String memeId = GatewayRequestParams.requirePathParam(httpRequest, "id");

      // 3) app 모듈 요청
      GetMemeResponse response = memeApplicationService.get(memeId);

      // 4) 응답
      StandardResponse<GetMemeResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    }catch (Exception e) {
      log.error("failed to get meme list", e);
      return ApiErrorResponses.serverError(
          "INTERNAL_SERVER_ERROR", "밈 목록 조회 중 오류가 발생했습니다.", t0);
    }
  }
}

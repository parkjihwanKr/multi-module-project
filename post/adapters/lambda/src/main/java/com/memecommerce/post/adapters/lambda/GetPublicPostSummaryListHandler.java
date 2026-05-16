package com.memecommerce.post.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.post.port.app.PostApplicationServiceV1;
import com.memecommerce.post.port.usecase.response.GetPublicPostSummaryResponse;
import java.util.List;

/*
 * Lambda Func name : get-post-summary-list-adapters
 * Route Path : GET /v1/posts/public-summary-list
 */
public class GetPublicPostSummaryListHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final PostApplicationServiceV1 postApplicationService;

  public GetPublicPostSummaryListHandler() {
    this(PlatformWiring.postApplicationService());
  }

  public GetPublicPostSummaryListHandler(PostApplicationServiceV1 postApplicationService) {
    this.postApplicationService = postApplicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();

    try {
      // 1) 공개 게시글 요약 목록 조회
      List<GetPublicPostSummaryResponse> responseList
          = postApplicationService.getSummaryList();

      // 2) 조회 결과를 표준 응답으로 변환
      StandardResponse<List<GetPublicPostSummaryResponse>> payload =
          StandardResponse.ok(responseList);

      // 3) API Gateway 성공 응답 반환
      return ApiSuccessResponses.ok(
          payload, t0, event.getRequestContext().getRequestId());
    } catch (BusinessException be) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(be.getErrorCode()),
          be.getErrorCode(),
          be.getMessage(),
          t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), "error", t0);
    }
  }
}
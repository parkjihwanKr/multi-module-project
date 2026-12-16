package com.memecommerce.post.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.post.port.app.PostApplicationServiceV1;
import com.memecommerce.post.port.usecase.response.GetPublicPostSummaryResponse;
import com.memecommerce.post.wiring.PostWiring;
import java.util.List;
import java.util.Objects;

/*
 * Lambda Func name : get-post-summary-list-adapters
 * Route Path : GET /v1/posts/public
 */
public class GetPublicPostSummaryListHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final PostApplicationServiceV1 applicationService;

  public GetPublicPostSummaryListHandler() {
    this(PostWiring.applicationService());
  }

  public GetPublicPostSummaryListHandler(PostApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();

    try {
      // 1) 공개 게시글 요약 목록 조회
      List<GetPublicPostSummaryResponse> responseList = applicationService.getSummaryList();

      // 2) 조회 결과를 표준 응답으로 변환
      StandardResponse<List<GetPublicPostSummaryResponse>> payload =
          StandardResponse.ok(responseList);

      // 3) API Gateway 성공 응답 반환
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, event.getRequestContext().getRequestId());
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), "error", startedAtNanos);
    }
  }
}

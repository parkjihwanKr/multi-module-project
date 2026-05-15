package com.memecommerce.post.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.post.api.converter.PostApiConverter;
import com.memecommerce.post.port.app.PostApplicationServiceV1;
import com.memecommerce.post.port.usecase.response.GetPostResponse;

/*
 * Lambda Func name : get-post-adapters
 * Route Path : GET /v1/posts/{id}
 */
public class GetPostHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final PostApplicationServiceV1 postApplicationService;

  public GetPostHandler() {
    this(PlatformWiring.postApplicationService());
  }

  public GetPostHandler(PostApplicationServiceV1 postApplicationService) {
    this.postApplicationService = postApplicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) 요청 처리 시간을 측정하기 위한 시작 시각 기록
    long t0 = System.nanoTime();

    // 2) API Gateway V2 이벤트를 공통 HTTP 요청 어댑터로 변환
    var httpRequest = new ApiGwV2RequestAdapter(event);

    try {
      // 3) Route Path에서 게시글 ID 추출
      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");
      String sub = AuthClaims.extractSub(httpRequest);
      String role = AuthClaims.extractRole(httpRequest);

      // 4) app 계층으로 게시글 단건 조회 요청
      GetPostResponse response = postApplicationService.get(
          PostApiConverter.toGetPostRequest(id, sub, role));

      // 5) 조회 결과를 표준 응답으로 감싸서 성공 응답 반환
      StandardResponse<GetPostResponse> payload = StandardResponse.ok(response);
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
          ErrorCode.SERVER_ERROR.getCode(), "에러", t0);
    }
  }
}

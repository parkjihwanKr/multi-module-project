package com.memecommerce.comment.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.comment.api.converter.CommentApiConverter;
import com.memecommerce.comment.port.app.CommentApplicationServiceV1;
import com.memecommerce.comment.port.usecase.response.GetCommentPageResponse;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.pagination.PageQueryParamNames;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.paltform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;

/*
 * 라우트 경로 : GET /v1/comments?postId={postId}
 * 람다 함수명 : get-comment-page-handler
 */
public class GetCommentPageHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final CommentApplicationServiceV1 commentApplicationService;

  public GetCommentPageHandler() {
    this(PlatformWiring.commentApplicationService());
  }

  public GetCommentPageHandler(CommentApplicationServiceV1 commentApplicationService) {
    this.commentApplicationService = commentApplicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) 요청 처리 시간 측정 시작
    long t0 = System.nanoTime();

    // 2) API Gateway 요청 어댑터 생성
    var httpRequest = new ApiGwV2RequestAdapter(event);

    try {
      // 3) 인증 사용자 sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(), t0);

      // 5) 인증 사용자 role 추출
      String role = AuthClaims.extractRole(httpRequest);

      // 6) 댓글 페이지 조회 대상 게시글 아이디 추출
      String postId = GatewayRequestParams.requireQueryParam(httpRequest, "postId");

      // 7) 페이지 요청값 생성
      PageRequest pageRequest = pageRequest(httpRequest);

      // 8) 댓글 페이지 조회 요청 변환 후 ApplicationService 호출
      PageResult<GetCommentPageResponse> responsePage =
          commentApplicationService.getPage(
              CommentApiConverter.toGetPageRequest(postId, sub, role, pageRequest));

      // 9) 표준 응답 객체 생성
      StandardResponse<PageResult<GetCommentPageResponse>> payload =
          StandardResponse.ok(responsePage);

      // 10) 댓글 페이지 조회 성공 응답 반환
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (BusinessException be) {
      // 11) 도메인/비즈니스 예외를 HTTP 응답으로 변환
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(be.getErrorCode()),
          be.getErrorCode(),
          be.getMessage(),
          t0);
    } catch (Exception e) {
      // 12) 예상하지 못한 서버 예외 응답 반환
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), "서버 오류가 발생했습니다.", t0);
    }
  }

  private static PageRequest pageRequest(ApiGwV2RequestAdapter request) {
    // 1) 커서 값 추출
    String cursor = request.queryParam(PageQueryParamNames.CURSOR);

    // 2) size 값을 기본값/최소값/최대값 기준으로 보정
    int size = PageRequest.parseIntOrClamp(
        request.queryParam(PageQueryParamNames.SIZE),
        PageRequestDefaults.DEFAULT_SIZE,
        PageRequestDefaults.MIN_SIZE,
        PageRequestDefaults.MAX_SIZE);

    // 3) 페이지 요청 객체 생성
    return PageRequest.of(size, cursor);
  }
}
package com.memecommerce.post.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.pagination.PageQueryParamNames;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.post.port.app.PostApplicationServiceV1;
import com.memecommerce.post.port.usecase.request.GetPostSummaryPageRequest;
import com.memecommerce.post.port.usecase.response.GetPostSummaryPageResponse;
import com.memecommerce.post.wiring.PostWiring;
import java.util.Objects;

/*
 * Lambda Func name : get-post-summary-page-adapters
 * Route Path :
 *   GET /v1/posts/summarized?cursor=xxx&size=15&sort=LATEST&status=ACTIVE&mine=true
 */
public class GetPostSummaryPageHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final PostApplicationServiceV1 applicationService;

  public GetPostSummaryPageHandler() {
    this(PostWiring.applicationService());
  }

  public GetPostSummaryPageHandler(PostApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) 요청 처리 시간을 측정하기 위한 시작 시각 기록
    long startedAtNanos = System.nanoTime();
    try {
      // 2) API Gateway V2 이벤트를 공통 HTTP 요청 어댑터로 변환
      var httpRequest = new ApiGwV2RequestAdapter(event);

      // 3) 로그인 사용자가 있으면 mine 필터 처리를 위해 sub 추출
      // 4) sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);

      String role = AuthClaims.extractRole(httpRequest);

      // 5) 커서 기반 페이지 조회 QueryStringParam 추출
      String cursor = PageRequest.trimToNull(httpRequest.queryParam(PageQueryParamNames.CURSOR));
      String sizeRaw = PageRequest.trimToNull(httpRequest.queryParam(PageQueryParamNames.SIZE));

      // 6) 게시글 목록 전용 QueryStringParam 추출
      String sortRaw = PageRequest.trimToNull(httpRequest.queryParam(PageQueryParamNames.SORT));
      String statusRaw = PageRequest.trimToNull(httpRequest.queryParam(PageQueryParamNames.STATUS));
      String mineRaw = PageRequest.trimToNull(httpRequest.queryParam(PageQueryParamNames.MINE));

      // 7) size가 없으면 기본값을 사용하고, 범위를 벗어나면 공통 정책 범위로 보정
      int size =
          PageRequest.parseIntOrClamp(
              sizeRaw,
              PageRequestDefaults.DEFAULT_SIZE,
              PageRequestDefaults.MIN_SIZE,
              PageRequestDefaults.MAX_SIZE);

      // 8) DDB 커서 기반 페이지 요청 객체 구성
      PageRequest pageRequest = PageRequest.of(size, cursor);

      // 9) 게시글 요약 페이지 조회 요청 객체 구성
      GetPostSummaryPageRequest request =
          GetPostSummaryPageRequest.of(
              pageRequest,
              sortRaw, // PostSortType.from(sortRaw),
              sub,
              role,
              statusRaw, // == null ? null : PostStatus.from(statusRaw),
              Boolean.parseBoolean(mineRaw));

      // 10) app 계층으로 게시글 요약 페이지 조회 요청
      PageResult<GetPostSummaryPageResponse> response = applicationService.getSummaryPage(request);

      // 11) 조회 결과를 표준 응답으로 감싸서 성공 응답 반환
      StandardResponse<PageResult<GetPostSummaryPageResponse>> payload =
          StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, event.getRequestContext().getRequestId());
    } catch (BusinessException exception) {
      // 12) 도메인 예외는 공통 HTTP 상태 코드로 매핑해 응답
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      // 13) 예상하지 못한 예외는 서버 에러 응답으로 반환
      return ApiErrorResponses.serverError(ErrorCode.SERVER_ERROR.getCode(), "에러", startedAtNanos);
    }
  }
}

package com.memecommerce.emoji.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.pagination.PageQueryParamNames;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.port.app.GetEmojiApplicationServiceV1;
import com.memecommerce.emoji.port.usecase.request.GetEmojiPackSummaryPageRequest;
import com.memecommerce.emoji.port.usecase.response.GetSummarizedEmojiPackResponse;
import com.memecommerce.emoji.port.usecase.sort.EmojiSortType;
import com.memecommerce.emoji.wiring.EmojiQueryWiring;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.util.Objects;

// Lambda Func name : "get-emojis-summary-page-adapters"
// Route Path :
//   GET /v1/emojis/summarized?cursor=xxx&size=20&sort=LATEST&status=ACTIVE&mine=true
public class GetEmojiPackSummaryPageHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final int DEFAULT_PAGE_SIZE = 20;

  private final GetEmojiApplicationServiceV1 applicationService;

  public GetEmojiPackSummaryPageHandler() {
    this(EmojiQueryWiring.applicationService());
  }

  public GetEmojiPackSummaryPageHandler(GetEmojiApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) 응답 처리 시간을 측정하기 위한 시작 시간을 기록한다.
    long startedAtNanos = System.nanoTime();
    try {
      // 2) API Gateway 요청을 공통 요청 어댑터로 변환한다.
      var httpRequest = new ApiGwV2RequestAdapter(event);

      if ("OPTIONS".equalsIgnoreCase(httpRequest.method())) {
        return ApiSuccessResponses.noContents(
            startedAtNanos, (context == null ? null : context.getAwsRequestId()));
      }

      // 3) 인증 토큰이 있으면 사용자 식별자 sub를 추출한다.
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);

      // 4) Emoji 요약 목록 조회에 필요한 QueryString 파라미터를 추출한다.
      String cursor = httpRequest.queryParam(PageQueryParamNames.CURSOR);
      String sizeRaw = httpRequest.queryParam(PageQueryParamNames.SIZE);
      String sortRaw = httpRequest.queryParam(PageQueryParamNames.SORT);
      String statusRaw = httpRequest.queryParam(PageQueryParamNames.STATUS);
      String mineRaw = httpRequest.queryParam(PageQueryParamNames.MINE);

      // 5) 요청 size가 없으면 기본 페이지 크기를 사용한다.
      int size =
          PageRequest.parseIntOrClamp(
              sizeRaw,
              DEFAULT_PAGE_SIZE,
              PageRequestDefaults.MIN_SIZE,
              PageRequestDefaults.MAX_SIZE);

      // 6) DynamoDB 커서 기반 페이지 요청 객체를 생성한다.
      PageRequest pageRequest = PageRequest.of(size, cursor);

      // 7) Emoji 요약 목록 조회 요청 객체를 조립한다.
      GetEmojiPackSummaryPageRequest request =
          GetEmojiPackSummaryPageRequest.of(
              pageRequest,
              EmojiSortType.from(sortRaw),
              sub,
              statusRaw,
              Boolean.parseBoolean(mineRaw));

      // 8) Emoji 요약 목록 페이지 조회를 ApplicationService에 위임한다.
      PageResult<GetSummarizedEmojiPackResponse> response =
          applicationService.getSummaryPage(request);

      // 9) Emoji 요약 목록 조회 결과를 표준 응답으로 감싸 반환한다.
      StandardResponse<PageResult<GetSummarizedEmojiPackResponse>> payload =
          StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, (context == null ? null : context.getAwsRequestId()));
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest("BAD-REQUEST", exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.unexpected(exception, startedAtNanos);
    }
  }
}

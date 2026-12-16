package com.memecommerce.memeemoji.adapters.lambda;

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
import com.memecommerce.memeemoji.contract.app.MemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.contract.sort.MemeEmojiSortType;
import com.memecommerce.memeemoji.contract.usecase.request.GetMemeEmojiSummaryPageRequest;
import com.memecommerce.memeemoji.contract.usecase.response.GetMemeEmojiSummaryResponse;
import com.memecommerce.memeemoji.wiring.MemeEmojiWiring;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.util.Objects;

/*
 * Lambda Func name : get-meme-emoji-summary-page-adapters
 * Route Path : GET /v1/meme-emojis/summarized?cursor=xxx&size=20&sort=LATEST&status=ACTIVE
 * */
public class GetMemeEmojiSummaryPageHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final MemeEmojiApplicationServiceV1 applicationService;

  public GetMemeEmojiSummaryPageHandler() {
    this(MemeEmojiWiring.applicationService());
  }

  public GetMemeEmojiSummaryPageHandler(MemeEmojiApplicationServiceV1 memeApplicationService) {
    this.applicationService = Objects.requireNonNull(memeApplicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) 시간 측정
    long startedAtNanos = System.nanoTime();
    try {
      var httpRequest = new ApiGwV2RequestAdapter(event);

      // 2) query string 추출
      String cursor = httpRequest.queryParam(PageQueryParamNames.CURSOR);
      String sizeRaw = httpRequest.queryParam(PageQueryParamNames.SIZE);
      String sortRaw = httpRequest.queryParam(PageQueryParamNames.SORT);
      String statusRaw = httpRequest.queryParam(PageQueryParamNames.STATUS);
      String reviewStageRaw = httpRequest.queryParam("reviewStage");
      String finalStageRaw = httpRequest.queryParam("finalStage");
      boolean mine = Boolean.parseBoolean(httpRequest.queryParam("mine"));
      String requesterSub =
          (mine || (finalStageRaw != null && !finalStageRaw.isBlank()))
              ? AuthClaims.extractSub(httpRequest)
              : null;
      String ownerSub = mine ? requesterSub : null;

      if ((mine || (finalStageRaw != null && !finalStageRaw.isBlank()))
          && (requesterSub == null || requesterSub.isBlank())) {
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);
      }

      // 3) page request 구성
      int size = PageRequestDefaults.DEFAULT_SIZE;
      if (sizeRaw != null && !sizeRaw.isBlank()) size = Integer.parseInt(sizeRaw.trim());

      PageRequest pageRequest = PageRequest.of(size, cursor);

      // 4) app request 구성
      GetMemeEmojiSummaryPageRequest request =
          GetMemeEmojiSummaryPageRequest.of(
              pageRequest,
              MemeEmojiSortType.from(sortRaw),
              ownerSub,
              requesterSub,
              statusRaw,
              reviewStageRaw,
              finalStageRaw,
              mine);

      // 5) 밈모지 요약 페이지 요청
      PageResult<GetMemeEmojiSummaryResponse> response = applicationService.getSummaryPage(request);

      // 6) 밈모지 요약 페이지 성공 응답 반환
      StandardResponse<PageResult<GetMemeEmojiSummaryResponse>> payload =
          StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, (context == null ? null : context.getAwsRequestId()));
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.unexpected(exception, startedAtNanos);
    }
  }
}

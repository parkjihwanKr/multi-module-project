package com.memecommerce.memeemoji.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.pagination.PageQueryParamNames;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.memeemoji.contract.app.MemeEmojiApplicationServiceV1;
import com.memecommerce.paltform.lambda.http.auth.AuthClaims;
import com.memecommerce.memeemoji.contract.usecase.request.GetMemeEmojiSummaryPageRequest;
import com.memecommerce.memeemoji.contract.usecase.response.GetMemeEmojiSummaryResponse;
import com.memecommerce.memeemoji.contract.sort.MemeEmojiSortType;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/*
 * Lambda Func name : get-meme-emoji-summary-page-adapters
 * Route Path : GET /v1/meme-emojis/summarized?cursor=xxx&size=20&sort=LATEST&status=ACTIVE&mine=true
 * */
@Slf4j
public class GetMemeEmojiSummaryPageHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final MemeEmojiApplicationServiceV1 memeEmojiApplicationService;

  public GetMemeEmojiSummaryPageHandler() {
    this(PlatformWiring.memeEmojiApplicationService());
  }

  public GetMemeEmojiSummaryPageHandler(MemeEmojiApplicationServiceV1 memeApplicationService) {
    this.memeEmojiApplicationService = Objects.requireNonNull(memeApplicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) 시간 측정
    long t0 = System.nanoTime();
    var httpRequest = new ApiGwV2RequestAdapter(event);

    try {
      // 2) sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(), t0);

      // 3) query string 추출
      String cursor = httpRequest.queryParam(PageQueryParamNames.CURSOR);
      String sizeRaw = httpRequest.queryParam(PageQueryParamNames.SIZE);
      String sortRaw = httpRequest.queryParam(PageQueryParamNames.SORT);
      String statusRaw = httpRequest.queryParam(PageQueryParamNames.STATUS);
      String mineRaw = httpRequest.queryParam(PageQueryParamNames.MINE);

      // 4) page request 구성
      int size = PageRequestDefaults.DEFAULT_SIZE;
      if (sizeRaw != null && !sizeRaw.isBlank()) size = Integer.parseInt(sizeRaw.trim());

      PageRequest pageRequest = PageRequest.of(size, cursor);

      // 5) app request 구성
      GetMemeEmojiSummaryPageRequest request
          = GetMemeEmojiSummaryPageRequest.of(
              pageRequest, MemeEmojiSortType.from(sortRaw),
          sub, statusRaw, Boolean.parseBoolean(mineRaw));

      // 6) 밈모지 요약 페이지 요청
      PageResult<GetMemeEmojiSummaryResponse> response =
          memeEmojiApplicationService.getSummaryPage(request);

      // 7) 밈모지 요약 페이지 성공 응답 반환
      StandardResponse<PageResult<GetMemeEmojiSummaryResponse>> payload =
          StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (IllegalArgumentException iae) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(),
          iae.getMessage(),
          t0
      );
    } catch (BusinessException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(),
          de.getMessage(),
          t0
      );
    } catch (Exception e) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(),
          e.getMessage(),
          t0
      );
    }
  }
}


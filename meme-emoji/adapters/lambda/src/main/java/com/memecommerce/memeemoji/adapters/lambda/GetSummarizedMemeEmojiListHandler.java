package com.memecommerce.memeemoji.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.domain.exception.DomainException;
import com.memecommerce.common.pagination.PageQueryParamNames;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.memeemoji.app.MemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import com.memecommerce.memeemoji.usecase.request.GetSummarizedMemeEmojiPageRequest;
import com.memecommerce.memeemoji.usecase.response.GetSummarizedMemeEmojiResponse;
import com.memecommerce.memeemoji.usecase.sort.MemeEmojiSortType;
import com.memecommerce.platform.adapters.core.response.ErrorCode;
import com.memecommerce.platform.adapters.lambda.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.response.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.response.ApiSuccessResponses;
import lombok.extern.slf4j.Slf4j;

/*
 * Lambda Func name : get-meme-emoji-adapters
 * Route Path : GET /v1/meme-emojis/summarized?cursor=xxx&size=20&sort=LATEST&status=ACTIVE&mine=true
 * */
@Slf4j
public class GetSummarizedMemeEmojiListHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final MemeEmojiApplicationServiceV1 memeEmojiApplicationService;

  public GetSummarizedMemeEmojiListHandler(MemeEmojiApplicationServiceV1 memeApplicationService){
    this.memeEmojiApplicationService = memeApplicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) 시간 측정
    long t0 = System.nanoTime();

    // 2) Sub 추출
    var httpRequest = new ApiGwV2RequestAdapter(event);
    String sub = AuthClaims.extractSub(httpRequest);
    try {
      // 1) PageRequest, Emoji 전용 QueryStringParam 추출
      String cursor = httpRequest.queryParam(PageQueryParamNames.CURSOR);
      String sizeRaw = httpRequest.queryParam(PageQueryParamNames.SIZE);
      String sortRaw = httpRequest.queryParam(PageQueryParamNames.SORT);
      String statusRaw = httpRequest.queryParam(PageQueryParamNames.STATUS);
      String mineRaw = httpRequest.queryParam(PageQueryParamNames.MINE);

      // 2) 첫 페이지 전용 : size가 없으면 기본 페이지 크기 사용
      int size = PageRequestDefaults.DEFAULT_SIZE;
      if (sizeRaw != null && !sizeRaw.isBlank()) size = Integer.parseInt(sizeRaw.trim());

      // 3) DDB 처리 기반의 커서 기반 공통 페이지 요청 처리
      PageRequest pageRequest = PageRequest.of(size, cursor);

      // 4) GetSummarizedEmojiPageRequest 조립
      GetSummarizedMemeEmojiPageRequest request = GetSummarizedMemeEmojiPageRequest.of(
          pageRequest, MemeEmojiSortType.from(sortRaw), sub,
          statusRaw == null || statusRaw.isBlank() ? null : MemeEmojiStatus.fromCode(statusRaw),
          Boolean.parseBoolean(mineRaw)
      );

      // 5) 대표 이미지만 처리된 밈모지 페이지 처리
      PageResult<GetSummarizedMemeEmojiResponse> response
          = memeEmojiApplicationService.getSummarized(request);

      // 6) 반환
      StandardResponse<PageResult<GetSummarizedMemeEmojiResponse>> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (IllegalStateException ise) {
      return ApiErrorResponses.serverError(
          ErrorCode.INVALID_JSON.getCode(), ise.getMessage(), t0);
    } catch (IllegalArgumentException iae) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), iae.getMessage(), t0);
    } catch (DomainException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(), de.getMessage(), t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), e.getMessage(), t0);
    }
  }
}

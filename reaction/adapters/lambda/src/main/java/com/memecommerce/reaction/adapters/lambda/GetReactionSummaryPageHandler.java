package com.memecommerce.reaction.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.pagination.PageQueryParamNames;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.reaction.api.converter.ReactionApiConverter;
import com.memecommerce.reaction.port.app.ReactionApplicationServiceV1;
import com.memecommerce.reaction.port.usecase.response.GetReactionSummaryPageResponse;

/*
 * target에 사용된 리액션 요약 페이지 핸들러
 * Route path :
 *  ex) GET /v1/reactions/summary?targetType=POST&targetId={id}&emojiType=DEFAULT&sort=MOST_REACTED
 * 정렬 기준 :
 *  - ReactionEmojiType : {DEFAULT, MEME_EMOJI}, 최신순/오래된 순, 가장 많은 이모지 순
 * Lambda Func name : "get-reaction-summary-page-adapters"
 */
public class GetReactionSummaryPageHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final String QUERY_TARGET_TYPE = "targetType";
  private static final String QUERY_TARGET_ID = "targetId";
  private static final String QUERY_EMOJI_TYPE = "emojiType";

  private static final String DEFAULT_EMOJI_TYPE = "DEFAULT";
  private static final String DEFAULT_SORT = "MOST_USED";

  private final ReactionApplicationServiceV1 reactionApplicationService;

  public GetReactionSummaryPageHandler() {
    this(PlatformWiring.reactionApplicationService());
  }

  public GetReactionSummaryPageHandler(
      ReactionApplicationServiceV1 reactionApplicationService) {
    this.reactionApplicationService = reactionApplicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    var httpRequest = new ApiGwV2RequestAdapter(event);

    try {
      // 1) target 식별 파라미터 추출
      String targetType = GatewayRequestParams.requireQueryParam(httpRequest, QUERY_TARGET_TYPE);
      String targetId = GatewayRequestParams.requireQueryParam(httpRequest, QUERY_TARGET_ID);

      // 2) 필터/정렬 파라미터 추출
      String emojiType = optionalQuery(
          httpRequest,
          QUERY_EMOJI_TYPE,
          DEFAULT_EMOJI_TYPE);

      String sort = optionalQuery(
          httpRequest,
          PageQueryParamNames.SORT,
          DEFAULT_SORT);

      // 2) target 기준 리액션 요약 페이지 조회
      PageResult<GetReactionSummaryPageResponse> response
          = reactionApplicationService.getSummaryPage(
          ReactionApiConverter.toGetSummaryPageRequest(
              targetType, targetId, emojiType, sort, toPageRequest(httpRequest)));

      // 3) 표준 성공 응답 반환
      return ApiSuccessResponses.ok(response, t0, context.getAwsRequestId());

    } catch (BusinessException be) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(be.getErrorCode()),
          be.getErrorCode(),
          be.getMessage(),
          t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), "SERVER-ERROR", t0);
    }
  }

  private PageRequest<G> toPageRequest(ApiGwV2RequestAdapter req) {
    // 1) cursor 기반 페이지 파라미터 추출
    String cursor = GatewayRequestParams.queryParamOrEmpty(
        req,
        PageQueryParamNames.CURSOR);

    // 2) size 파라미터를 기본/최소/최대 범위 안으로 보정
    int size = PageRequest.parseIntOrClamp(
        GatewayRequestParams.queryParamOrEmpty(req, PageQueryParamNames.SIZE),
        PageRequestDefaults.DEFAULT_SIZE,
        PageRequestDefaults.MIN_SIZE,
        PageRequestDefaults.MAX_SIZE);

    // 3) 공통 PageRequest 생성
    return PageRequest.of(size, cursor);
  }

  private String optionalQuery(
      ApiGwV2RequestAdapter req, String name, String defaultValue) {
    // 1) 선택 QueryString 값 추출
    String value = GatewayRequestParams.queryParamOrEmpty(req, name);

    // 2) 값이 없으면 기본값 반환
    if (value.isBlank()) return defaultValue;

    // 3) 공백 제거된 값 반환
    return value;
  }
}

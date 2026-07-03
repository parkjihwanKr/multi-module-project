package com.memecommerce.promotion.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.pagination.PageQueryParamNames;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.promotion.api.converter.PromotionApiConverter;
import com.memecommerce.promotion.port.app.PromotionApplicationServiceV1;
import com.memecommerce.promotion.port.usecase.request.GetPromotionSummaryPageRequest;
import com.memecommerce.promotion.port.usecase.response.GetPromotionSummaryResponse;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : get-promotion-summary-page-adapters
// Route Path : GET /v1/promotions?size=5&cursor=...
@Slf4j
public class GetPromotionSummaryPageHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final PromotionApplicationServiceV1 promotionApplicationService;

  public GetPromotionSummaryPageHandler(
      PromotionApplicationServiceV1 promotionApplicationService) {
    this.promotionApplicationService = promotionApplicationService;
  }

//  public GetPromotionSummaryPageHandler() {
//    this(PlatformWiring.promotionApplicationService());
//  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    var httpRequest = new ApiGwV2RequestAdapter(event);

    try {
      PageRequest pageRequest = toPageRequest(httpRequest);

      PageResult<GetPromotionSummaryResponse> responsePage =
          promotionApplicationService.getSummaryPage(
              PromotionApiConverter.toGetPromotionSummaryPageRequest(pageRequest));
      StandardResponse<PageResult<GetPromotionSummaryResponse>> payload =
          StandardResponse.ok(responsePage);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (BusinessException e) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(e.getErrorCode()),
          e.getErrorCode(),
          e.getMessage(),
          t0);
    } catch (IllegalArgumentException e) {
      return ApiErrorResponses.badRequest(ErrorCode.BAD_REQUEST.getCode(), e.getMessage(), t0);
    } catch (Exception e) {
      log.error("Get promotion summary page failed.", e);
      return ApiErrorResponses.serverError("SERVER-ERROR", "서버 오류", t0);
    }
  }

  private static PageRequest toPageRequest(ApiGwV2RequestAdapter request) {
    return PageRequest.of(
        PageRequest.parseIntOr(
            GatewayRequestParams.queryParamOrEmpty(request, PageQueryParamNames.SIZE),
            GetPromotionSummaryPageRequest.DEFAULT_SIZE),
        GatewayRequestParams.queryParamOrEmpty(request, PageQueryParamNames.CURSOR));
  }
}

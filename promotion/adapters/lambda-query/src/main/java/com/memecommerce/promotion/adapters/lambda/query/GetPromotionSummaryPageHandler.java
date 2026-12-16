package com.memecommerce.promotion.adapters.lambda.query;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.pagination.PageQueryParamNames;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.promotion.api.converter.PromotionApiConverter;
import com.memecommerce.promotion.contract.app.GetPromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.request.GetPromotionSummaryPageRequest;
import com.memecommerce.promotion.contract.usecase.response.GetPromotionSummaryResponse;
import com.memecommerce.promotion.wiring.query.PromotionQueryWiring;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : get-promotion-summary-page-adapters
// Route Path : GET /v1/promotions?size=20&status=<status>&cursor=...
@Slf4j
public class GetPromotionSummaryPageHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final GetPromotionApplicationServiceV1 applicationService;

  public GetPromotionSummaryPageHandler(GetPromotionApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  public GetPromotionSummaryPageHandler() {
    this(PromotionQueryWiring.applicationService());
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      var httpRequest = new ApiGwV2RequestAdapter(event);

      PageRequest pageRequest = toPageRequest(httpRequest);
      String status = httpRequest.queryParam(PageQueryParamNames.STATUS);

      PageResult<GetPromotionSummaryResponse> responsePage =
          applicationService.getSummaryPage(
              PromotionApiConverter.toGetPromotionSummaryPageRequest(pageRequest, status));
      StandardResponse<PageResult<GetPromotionSummaryResponse>> payload =
          StandardResponse.ok(responsePage);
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
      log.error("Get promotion summary page failed.", exception);
      return ApiErrorResponses.serverError("SERVER-ERROR", "서버 오류", startedAtNanos);
    }
  }

  private static PageRequest toPageRequest(ApiGwV2RequestAdapter request) {
    return PageRequest.of(
        PageRequest.parseIntOrClamp(
            GatewayRequestParams.queryParamOrEmpty(request, PageQueryParamNames.SIZE),
            GetPromotionSummaryPageRequest.DEFAULT_SIZE,
            1,
            GetPromotionSummaryPageRequest.MAX_SIZE),
        GatewayRequestParams.queryParamOrEmpty(request, PageQueryParamNames.CURSOR));
  }
}

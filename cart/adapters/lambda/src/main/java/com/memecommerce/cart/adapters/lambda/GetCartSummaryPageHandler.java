package com.memecommerce.cart.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.cart.api.converter.CartApiConverter;
import com.memecommerce.cart.port.app.CartApplicationServiceV1;
import com.memecommerce.cart.port.usecase.response.GetCartSummaryPageResponse;
import com.memecommerce.cart.wiring.CartWiring;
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
import java.util.Objects;

/*
 * Lambda Function Name : get-cart-summary-page-adapters
 * Route Path           : GET /v1/carts/summary?cursor=xxx&size=20&status=ACTIVE
 */
public class GetCartSummaryPageHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final CartApplicationServiceV1 applicationService;

  public GetCartSummaryPageHandler(CartApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  public GetCartSummaryPageHandler() {
    this(CartWiring.applicationService());
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      var httpRequest = new ApiGwV2RequestAdapter(event);

      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);

      PageResult<GetCartSummaryPageResponse> responsePage =
          applicationService.getSummaryPage(
              CartApiConverter.toGetSummaryPageRequest(
                  sub,
                  toPageRequest(httpRequest),
                  httpRequest.queryParam(PageQueryParamNames.STATUS)));

      StandardResponse<PageResult<GetCartSummaryPageResponse>> payload =
          StandardResponse.ok(responsePage);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, (context == null ? null : context.getAwsRequestId()));
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest(
          ErrorCode.VALID_ERROR.getCode(), exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), "SERVER-ERROR", startedAtNanos);
    }
  }

  private PageRequest toPageRequest(ApiGwV2RequestAdapter httpRequest) {
    String cursor = PageRequest.trimToNull(httpRequest.queryParam(PageQueryParamNames.CURSOR));
    int size =
        PageRequest.parseIntOrClamp(
            httpRequest.queryParam(PageQueryParamNames.SIZE),
            PageRequestDefaults.DEFAULT_SIZE,
            PageRequestDefaults.MIN_SIZE,
            PageRequestDefaults.MAX_SIZE);
    return PageRequest.of(size, cursor);
  }
}

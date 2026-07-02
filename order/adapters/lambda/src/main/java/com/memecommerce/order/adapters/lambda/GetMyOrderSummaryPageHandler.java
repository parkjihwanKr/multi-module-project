package com.memecommerce.order.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.pagination.PageQueryParamNames;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.api.converter.OrderApiConverter;
import com.memecommerce.order.contract.app.OrderApplicationServiceV2;
import com.memecommerce.order.contract.usecase.response.GetMyOrderResponse;
import com.memecommerce.order.wiring.OrderWiring;
import com.memecommerce.paltform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.util.Map;

// Lambda Func name : get-my-order-summary-page-adapters
// Route Path : GET /v1/orders/me?cursor=xxx&size=20&status=PAYMENT_PENDING&type=EMOJI_ITEM
// type : PRODUCT, EMOJI_ITEM (MEME_EMOJI && EMOJI), EMOJI, MEME_EMOJI
public class GetMyOrderSummaryPageHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final OrderApplicationServiceV2 applicationService;
  public GetMyOrderSummaryPageHandler(OrderApplicationServiceV2 applicationService) {
    this.applicationService = applicationService;
  }

  public GetMyOrderSummaryPageHandler() {
    this(OrderWiring.applicationService(
        null, null,
        null, null,
        null, null,
        null, null,
        null, null, null));
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) 시간 조회
    long t0 = System.nanoTime();
    var httpRequest = new ApiGwV2RequestAdapter(event);

    // 2) sub 추출
    String sub = AuthClaims.extractSub(httpRequest);
    if (sub == null || sub.isBlank())
      return ApiErrorResponses.forbidden(
          GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
          GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(), t0);

    try {
      // 3) QueryStringParameter 추출
      Map<String, String> qs = event.getQueryStringParameters();

      String cursor =
          qs == null ? null : PageRequest.trimToNull(qs.get(PageQueryParamNames.CURSOR));
      int size =
          PageRequest.parseIntOrClamp(
              qs == null ? null : qs.get(PageQueryParamNames.SIZE),
              PageRequestDefaults.DEFAULT_SIZE,
              PageRequestDefaults.MIN_SIZE,
              PageRequestDefaults.MAX_SIZE);

      String status =
          qs == null ? null : PageRequest.trimToNull(qs.get(PageQueryParamNames.STATUS));
      String type = qs == null ? null : PageRequest.trimToNull(qs.get("type"));

      // 4) PageRequest 조립
      PageRequest pageRequest = PageRequest.of(size, cursor);

      // 5) 나의 주문 요약 페이지 요청
      PageResult<GetMyOrderResponse> result =
          applicationService.getMySummaryPage(
              OrderApiConverter.toGetMyOrderPageRequest(sub, status, type, pageRequest));

      // 6) 나의 주문 요약 페이지 최종 응답
      StandardResponse<PageResult<GetMyOrderResponse>> payload = StandardResponse.ok(result);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (IllegalArgumentException iae) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), iae.getMessage(), t0);
    } catch (BusinessException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(),
          de.getMessage(),
          t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), e.getMessage(), t0);
    }
  }
}


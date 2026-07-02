package com.memecommerce.order.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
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
import com.memecommerce.order.contract.usecase.response.GetMyItemOrderResponse;
import com.memecommerce.order.wiring.OrderWiring;
import com.memecommerce.paltform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.util.Map;

// Lambda Func name : get-my-item-order-summary-page-adapters
// Route Path : GET /v1/orders/summarized?cursor=xxx&size=10&status=PAYMENT_PENDING&type="EMOJI_ITEM"
// type : PRODUCT, EMOJI_ITEM (MEME_EMOJI && EMOJI), EMOJI, MEME_EMOJI
public class GetMyItemOrderSummaryPageHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final OrderApplicationServiceV2 applicationService;
  public GetMyItemOrderSummaryPageHandler(OrderApplicationServiceV2 applicationService) {
    this.applicationService = applicationService;
  }

  public GetMyItemOrderSummaryPageHandler() {
    this(OrderWiring.applicationService(
        null, null,
        null, null,
        null, null,
        null, null,
        null, null, null));
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context) {

    long t0 = System.nanoTime();
    var request = new ApiGwV2RequestAdapter(event);

    try {
      // 1) sub 추출
      String sub = AuthClaims.extractSub(request);
      if (sub == null || sub.isBlank()) {
        return ApiErrorResponses.forbidden(
            ErrorCode.FORBIDDEN.getCode(), "인증 정보가 jwt token 안에 존재하지 않습니다.", t0);
      }

      // 2) queryStringParam 추출
      Map<String, String> qs =
          event.getQueryStringParameters() == null ? Map.of() : event.getQueryStringParameters();
      String cursor = PageRequest.trimToNull(qs.get(PageQueryParamNames.CURSOR));

      int itemSize = 10;
      int size = PageRequest.parseIntOrClamp(
          qs.get(PageQueryParamNames.SIZE), itemSize,
          PageRequestDefaults.MIN_SIZE, PageRequestDefaults.MAX_SIZE);
      String status = PageRequest.trimToNull(qs.get(PageQueryParamNames.STATUS));
      String type = PageRequest.trimToNull(qs.get("type"));

      // 3) PageRequest 조립
      PageRequest pageRequest = PageRequest.of(size, cursor);

      // 4) 나의 상품 주문 현황 조회
      PageResult<GetMyItemOrderResponse> myPageResult =
          applicationService.getMyItemSummaryPage(
              OrderApiConverter.toGetMyItemOrderPageRequest(sub, status, type, pageRequest));

      // 5) 나의 상품 주문 현황 최종 응답
      StandardResponse<PageResult<GetMyItemOrderResponse>> payload = StandardResponse.ok(myPageResult);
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


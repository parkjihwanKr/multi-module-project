package com.memecommerce.order.adapters.lambda;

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
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.service.OrderServiceV1;
import com.memecommerce.order.port.usecase.general.result.GetMyOrderResult;
import com.memecommerce.platform.adapters.core.response.ErrorCode;
import com.memecommerce.platform.adapters.lambda.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.response.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import java.util.Map;

// Lambda Func name : get-summarized-my-orders-adapters
// Route Path : GET /v1/orders/me?cursor=xxx&size=20&status=PAYMENT_PENDING
public class GetSummarizedMyOrderListHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final OrderServiceV1 orderService = PlatformWiring.orderService();

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    var request = new ApiGwV2RequestAdapter(event);

    // 2) sub 추출
    String sub = AuthClaims.extractSub(request);
    if (sub == null || sub.isBlank())
      return ApiErrorResponses.forbidden(
          ErrorCode.FORBIDDEN.getCode(), "인증 정보가 없습니다.", t0);

    try {
      // 2) QueryStringParameters 파싱 (cursor 기반)
      Map<String, String> qs = event.getQueryStringParameters();

      String cursor = qs == null ? null : PageRequest.trimToNull(qs.get(PageQueryParamNames.CURSOR));
      int size = PageRequest.parseIntOrClamp(
          qs == null ? null : qs.get(PageQueryParamNames.SIZE),
          PageRequestDefaults.DEFAULT_SIZE,
          PageRequestDefaults.MIN_SIZE,
          PageRequestDefaults.MAX_SIZE);

      // 3) OrderApplicationServiceImplV2#getMyOrderPage 요청 커멘드 구성
      String status = qs == null ? null :
          PageRequest.trimToNull(qs.get(PageQueryParamNames.STATUS));
      PageRequest pageRequest = PageRequest.of(size, cursor);

      // 4) 나의 주문 페이지 조회
      PageResult<Order> orderPageResult =
          orderService.getMyOrderPage(sub, status, pageRequest);
      PageResult<GetMyOrderResult> getMyOrderResultPageResult =
          orderPageResult.mapItems(GetMyOrderResult::toGetMyOrderResult);

      // 5) 응답
      StandardResponse<PageResult<GetMyOrderResult>> payload
          = StandardResponse.ok(getMyOrderResultPageResult);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (IllegalArgumentException iae) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), iae.getMessage(), t0);
    } catch (DomainException be) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(be.getErrorCode()),
          be.getErrorCode(), be.getMessage(), t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), e.getMessage(), t0);
    }
  }
}

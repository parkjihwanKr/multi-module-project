package com.memecommerce.order.api.handler;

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
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.order.api.converter.OrderApiConverter;
import com.memecommerce.order.api.view.OrderView;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.service.OrderServiceV1;
import com.memecommerce.platform.adapters.lambda.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.ApiSuccessResponses;
import com.memecommerce.platform.adapters.lambda.ErrorCode;
import com.memecommerce.platform.adapters.lambda.order.OrderPorts;
import com.memecommerce.platform.adapters.lambda.user.UserPorts;
import com.memecommerce.user.port.service.UserServiceV1;
import java.util.Map;

// Lambda Func name : orders-api-get-my-page
// Route Path : GET /v1/orders/me?cursor=xxx&size=20&status=PREPARE
public class GetMyOrderPageHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final UserServiceV1 userService = UserPorts.userService();
  private static final OrderServiceV1 orderService = OrderPorts.orderService();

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

      String status = qs == null ? null : PageRequest.trimToNull(qs.get(PageQueryParamNames.STATUS));
      PageRequest pageRequest = PageRequest.of(size, cursor);

      // 3) 유저 확인
      userService.validateUserOrThrow(sub);

      // 4) 서비스 호출
      PageResult<Order> result
          = orderService.getMyOrderPage(sub, status, pageRequest);

      // 5) 응답
      return ApiSuccessResponses.ok(
          OrderView.toMyPageView(result), t0, context.getAwsRequestId());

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

package com.memecommerce.order.api.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.domain.exception.DomainException;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.service.OrderServiceV1;
import com.memecommerce.platform.adapters.lambda.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.ErrorCode;
import com.memecommerce.platform.adapters.lambda.GatewayRequestParams;
import com.memecommerce.platform.adapters.lambda.order.OrderPorts;
import com.memecommerce.platform.adapters.lambda.product.ProductPorts;
import com.memecommerce.platform.adapters.lambda.user.UserPorts;
import com.memecommerce.product.port.service.ProductServiceV1;
import com.memecommerce.user.port.service.UserServiceV1;

// Lambda Func name : orders-api-patch
// Route Path : PATCH /v1/orders/{orderId}
public class PatchMyOrderHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final OrderServiceV1 orderService = OrderPorts.orderService();
  private static final ProductServiceV1 productService = ProductPorts.productService();
  private static final UserServiceV1 userService = UserPorts.userService();
  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context) {
    // 1) sub 검증
    long t0 = System.nanoTime();
    var request = new ApiGwV2RequestAdapter(event);

    // 2) sub 추출
    String sub = AuthClaims.extractSub(request);
    if (sub == null || sub.isBlank())
      return ApiErrorResponses.forbidden(
          ErrorCode.FORBIDDEN.getCode(), "인증 정보가 없습니다.", t0);

    try {
      // 3) 사용자 인증
      userService.validateUserOrThrow(sub);

      // 4) 주문 정보 존재하는지?
      String orderId = GatewayRequestParams.requirePathParam(request, "orderId");
      Order order = orderService.findByIdAndSub(orderId, sub);

      // 5) 해당 주문 상품도 존재하는지?
      productService.findOnSaleById(order.getProductId());

      return null;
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

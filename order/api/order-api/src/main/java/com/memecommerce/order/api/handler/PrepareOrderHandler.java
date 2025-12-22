package com.memecommerce.order.api.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.domain.exception.DomainException;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.order.api.view.OrderView;
import com.memecommerce.order.port.dto.PrepareOrderResult;
import com.memecommerce.order.port.service.OrderServiceV1;
import com.memecommerce.platform.adapters.lambda.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.ApiSuccessResponses;
import com.memecommerce.platform.adapters.lambda.ErrorCode;
import com.memecommerce.platform.adapters.lambda.order.OrderPorts;
import com.memecommerce.platform.adapters.lambda.product.ProductPorts;
import com.memecommerce.platform.adapters.lambda.reservation.ReservationPorts;
import com.memecommerce.platform.adapters.lambda.user.UserPorts;
import com.memecommerce.product.port.service.ProductServiceV1;
import com.memecommerce.reservation.port.service.InventoryReservationServiceV1;
import com.memecommerce.reservation.port.view.ReservationSnapshotView;
import com.memecommerce.user.port.service.UserServiceV1;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

// Lambda Func name : orders-api-prepare
// Route Path : /v1/products/{productId}/orders/prepare
/**
 * orders-api이지만, API GATEWAY는 product-api로 정의함.
 * 이유 : order-api base url : `/v1` product-api base url : `/v1/products`
 * API GATEWAY는 prefix에 강하게 의존하여, 아무리 order-api안에 PrepareOrderHandler를 넣어도
 * prefix `/v1/products/**` 규칙에 의해서 products-api 안에서 PrepareOrderHandler를 찾기 때문
 */
@Slf4j
public class PrepareOrderHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final UserServiceV1 userService = UserPorts.userService();
  private static final ProductServiceV1 productService = ProductPorts.productService();
  private static final OrderServiceV1 orderService = OrderPorts.orderService();
  private static final InventoryReservationServiceV1 inventoryReservationService
      = ReservationPorts.inventoryReservationService();

  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context){
    // 1) sub 검증
    long t0 = System.nanoTime();
    ApiGwV2RequestAdapter request = new ApiGwV2RequestAdapter(event);
    String sub = AuthClaims.extractSub(request);
    if (sub == null || sub.isBlank())
      return ApiErrorResponses.forbidden("UNAUTHORIZED", "유효한 사용자 정보가 없습니다.", t0);

    try {
      // 2-1) route path parameter productId 추출
      String productId = extractParam(request, "productId");
      isEmpty(productId, t0);

      // 2-2) route query Param 추출
      String overwriteParam = extractQueryParam(request, "overwriteExisting");
      // productPrice
      String price = extractQueryParam(request, "price");
      // orderedProductQuantity
      String quantity = extractQueryParam(request, "qty");

      isEmpty(overwriteParam, t0); isEmpty(price, t0); isEmpty(quantity, t0);

      boolean overwriteExisting = "true".equalsIgnoreCase(overwriteParam);
      BigDecimal productPrice = BigDecimal.valueOf(Long.parseLong(price));
      Long orderedProductQuantity = Long.parseLong(quantity);

      // 3) Order 약식 준비 검증(orderId, idempotencyKey, orderStatus)
      String orderedNickname = userService.getNickname(sub);
      productService.findOnSaleById(productId);
      PrepareOrderResult por
          = orderService.prepare(
              productId, orderedNickname, overwriteExisting, productPrice, orderedProductQuantity);

      // 4) 상품 주문에 대한 재고 락 10분 -> 15분 상향 조정
      ReservationSnapshotView reservationViewSnapshot
          = inventoryReservationService.hold(
          por.order().getId(), por.order().getProductId(), por.order().getQuantity(),
          sub, por.order().getIdempotencyKey(), Duration.ofMinutes(15L));

      // 5) OrderView
      OrderView view = OrderView.toIdempotencyKeyView(
          por.order().getId(), por.order().getIdempotencyKey(),
          por.order().getStatus().getCode(), reservationViewSnapshot.getExpiresAt(),
          por.hasExisting());

      // 6) 응답 반환
      StandardResponse<OrderView> payload = StandardResponse.ok(view);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());

    } catch (IllegalArgumentException e) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", e.getMessage(), t0);
    } catch (NullPointerException npe) {
      log.error("NPE in PrepareOrderHandler", npe);
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), "Internal server error", t0);
    } catch (IllegalStateException ise) {
      log.error("state error", ise);
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), ise.getMessage(), t0);
    } catch (ConditionalCheckFailedException ccfe) {
      return ApiErrorResponses.conflict(
          ErrorCode.CONFLICT.getCode(), ccfe.getMessage(), t0);
    } catch (DomainException de) {
      String errorCode = de.getErrorCode();
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(errorCode), errorCode, de.getMessage(), t0);
    } catch (Exception e) {
      log.error("create order error", e);
      return ApiErrorResponses.serverError("SERVER-ERROR", e.getMessage(), t0);
    }
  }

  private void isEmpty(String parameter, long t0){
    if (parameter.isEmpty())
      ApiErrorResponses.badRequest(
          "BAD_REQUEST", "productId path parameter가 비어 있습니다.", t0);
  }

  private String extractParam(ApiGwV2RequestAdapter request, String myParamName){
    return Optional.ofNullable(request.pathParam(myParamName))
        .map(String::trim)
        .orElse("");
  }

  private String extractQueryParam(ApiGwV2RequestAdapter request, String myParamName) {
    return Optional.ofNullable(request.queryParam(myParamName))
        .map(String::trim)
        .orElse("");
  }
}

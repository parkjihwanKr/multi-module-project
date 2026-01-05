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
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.order.api.view.OrderDetailsView;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.service.OrderServiceV1;
import com.memecommerce.platform.adapters.lambda.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.ApiSuccessResponses;
import com.memecommerce.platform.adapters.lambda.ErrorCode;
import com.memecommerce.platform.adapters.lambda.order.OrderPorts;
import com.memecommerce.platform.adapters.lambda.product.ProductPorts;
import com.memecommerce.platform.adapters.lambda.user.UserPorts;
import com.memecommerce.product.port.service.ProductServiceV1;
import com.memecommerce.product.port.snapshot.ProductThumbnailSnapshot;
import com.memecommerce.user.port.service.UserServiceV1;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

// Lambda Func name : orders-api-get-summarized
// Route Path : GET /v1/orders/summarized?cursor=xxx&size=20&status=PREPARE
public class GetMyProductOrderSummaryPageHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final UserServiceV1 userService = UserPorts.userService();
  private static final ProductServiceV1 productService = ProductPorts.productService();
  private static final OrderServiceV1 orderService = OrderPorts.orderService();
  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context) {
    // 1) productOwnerSub 검증
    long t0 = System.nanoTime();
    var request = new ApiGwV2RequestAdapter(event);

    // 2) productOwnerSub 추출
    String productOwnerSub = AuthClaims.extractSub(request);
    if (productOwnerSub == null || productOwnerSub.isBlank())
      return ApiErrorResponses.forbidden(
          ErrorCode.FORBIDDEN.getCode(), "인증 정보가 없습니다.", t0);
    try {
      // 3) 사용자 검증
      userService.validateSellerOrAdminOrThrow(productOwnerSub);

      // 4) queryStringParam 추출
      Map<String, String> qs = event.getQueryStringParameters();

      String cursor = qs == null ? null : PageRequest.trimToNull(qs.get(PageQueryParamNames.CURSOR));
      int size = PageRequest.parseIntOrClamp(
          qs == null ? null : qs.get(PageQueryParamNames.SIZE),
          PageRequestDefaults.DEFAULT_SIZE,
          PageRequestDefaults.MIN_SIZE,
          PageRequestDefaults.MAX_SIZE);

      String status = qs == null ? null : PageRequest.trimToNull(qs.get(PageQueryParamNames.STATUS));
      PageRequest pageRequest = PageRequest.of(size, cursor);

      // 5) myProductOrderPage 생성 
      // 즉, 내가 주문한 상품을 보는게 아니라, 내 상품을 주문한 사람들의 페이지를 요약해서 보여주는 페이지
      PageResult<Order> myProductOrderPage
          = orderService.getMyProductOrderPage(productOwnerSub, status, pageRequest);

      // 6) 해당 주문의 상품 Thumbnail 생성
      PageResult<OrderDetailsView> viewPage =
          myProductOrderPage.flatMapItems(orders -> {
            Set<String> distinctProductIds = orders.stream()
                .map(Order::getProductId)
                .collect(Collectors.toCollection(LinkedHashSet::new));

            List<ProductThumbnailSnapshot> thumbnails =
                productService.batchFindThumbnailsByIds(distinctProductIds);

            return OrderDetailsView.from(orders, thumbnails);
          });

      // 7) 응답 뷰 생성
      StandardResponse<PageResult<OrderDetailsView>> view = StandardResponse.ok(viewPage);
      return ApiSuccessResponses.ok(view, t0, event.getRequestContext().getRequestId());
    }catch (IllegalArgumentException iae) {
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

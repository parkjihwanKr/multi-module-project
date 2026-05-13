package com.memecommerce.order.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.app.policy.get.GetOrderPolicyV1;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.app.OrderQueryApplicationServiceV1;
import com.memecommerce.order.port.service.OrderQueryServiceV1;
import com.memecommerce.order.port.usecase.general.request.GetMyOrderPageRequest;
import com.memecommerce.order.port.usecase.general.request.GetMyProductOrderPageRequest;
import com.memecommerce.order.port.usecase.general.result.GetMyOrderResult;
import com.memecommerce.order.port.usecase.general.result.GetMyProductOrderResult;
import com.memecommerce.order.port.usecase.query.GetMyOrderPageQuery;
import com.memecommerce.order.port.usecase.query.GetMyProductOrderPageQuery;
import com.memecommerce.order.port.usecase.request.GetOrderRequest;
import com.memecommerce.order.port.usecase.response.GetOrderResponse;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderQueryApplicationServiceImplV1 implements OrderQueryApplicationServiceV1 {
  private final UserQueryOutboundPortV1 userOutboundPort;
  private final OrderQueryServiceV1 orderQueryService;
  private final GetOrderPolicyV1 getOrderPolicy;

  @Override
  public GetOrderResponse get(GetOrderRequest request) {
    // 1) 사용자 조회
    userOutboundPort.validateUserOrThrow(request.getSub());

    // 2) 주문 조회 요청
    Order order = orderQueryService.getById(request.getId());
    getOrderPolicy.plan(request, order);

    // 3) 최종 응답
    return GetOrderResponse.from(order);
  }

  @Override
  public PageResult<GetMyOrderResult> getMySummarizedPage(GetMyOrderPageRequest request) {
    // 1) 사용자 조회
    userOutboundPort.validateUserOrThrow(request.getSub());

    // 2) 나의 주문 페이지 조회 요청
    PageResult<Order> myOrderPageResult =
        orderQueryService.getMyOrderPage(
            GetMyOrderPageQuery.of(
                request.getSub(), request.getStatus(), request.getPageRequest()));

    // 3) 최종 응답
    return myOrderPageResult.mapItems(GetMyOrderResult::toGetMyOrderResult);
  }

  @Override
  public PageResult<GetMyProductOrderResult> getMyProductSummarizedPage(
      GetMyProductOrderPageRequest request) {
    // 1) 판매자 조회
    userOutboundPort.validateSellerOrThrow(request.getSub());

    // 2) 나의 판매 상품 주문 페이지 요청
    PageResult<Order> myProductOrderPageResult =
        orderQueryService.getMyProductOrderPage(
            GetMyProductOrderPageQuery.of(
                request.getSub(), request.getStatus(), request.getPageRequest()));

    // 3) 최종 응답
    return myProductOrderPageResult.mapItems(GetMyProductOrderResult::toGetMyProductOrderResult);
  }
}

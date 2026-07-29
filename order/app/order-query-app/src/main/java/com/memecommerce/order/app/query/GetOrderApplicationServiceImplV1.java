package com.memecommerce.order.app.query;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.app.query.policy.GetOrderPolicyImplV1;
import com.memecommerce.order.contract.app.GetOrderApplicationServiceV1;
import com.memecommerce.order.contract.usecase.request.GetMyItemOrderPageRequest;
import com.memecommerce.order.contract.usecase.request.GetMyOrderPageRequest;
import com.memecommerce.order.contract.usecase.request.GetOrderRequest;
import com.memecommerce.order.contract.usecase.response.GetMyItemOrderResponse;
import com.memecommerce.order.contract.usecase.response.GetMyOrderResponse;
import com.memecommerce.order.contract.usecase.response.GetOrderResponse;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderTerminationReason;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.port.query.service.OrderQueryServiceV1;
import com.memecommerce.order.port.query.usecase.GetMyOrderPageQuery;
import com.memecommerce.order.port.query.usecase.GetMyProductOrderPageQuery;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GetOrderApplicationServiceImplV1 implements GetOrderApplicationServiceV1 {
  private final OrderQueryServiceV1 orderQueryService;
  private final GetOrderPolicyImplV1 policy;

  @Override
  public GetOrderResponse get(GetOrderRequest request) {
    // 2) 주문 조회 요청
    Order order = orderQueryService.getById(request.getId());
    policy.plan(request, order);

    // 3) 최종 응답
    return GetOrderResponse.of(
        order.getId(),
        order.getOrderType() == null ? null : order.getOrderType().getCode(),
        order.getTargetId(),
        order.getQuantity(),
        order.getStatus() == null ? null : order.getStatus().getCode(),
        order.getIdempotencyKey(),
        order.getTotalPrice(),
        order.getCreatedAt(),
        order.getPaidAt(),
        order.getCancelledAt(),
        cancelReasonDisplay(order.getCancelReason()),
        order.getItemName(),
        order.getItemDescription(),
        order.getItemCoverImageKey(),
        order.getItemOwnerNickname(),
        order.getRecipientName(),
        order.getRecipientPhoneNumber(),
        order.getRecipientAddress(),
        order.getShippingMemo());
  }

  @Override
  public PageResult<GetMyOrderResponse> getMySummaryPage(GetMyOrderPageRequest request) {
    // 1) 사용자 조회

    // 2) 나의 주문 페이지 조회 요청
    PageResult<Order> myOrderPageResult =
        orderQueryService.getMyOrderPage(
            GetMyOrderPageQuery.of(
                request.getSub(),
                request.getStatus(),
                toOrderTypes(request.getOrderTypeCodes()),
                request.getPageRequest()));

    // 3) 최종 응답
    return myOrderPageResult.mapItems(GetOrderApplicationServiceImplV1::toGetMyOrderResponse);
  }

  @Override
  public PageResult<GetMyItemOrderResponse> getMyItemSummaryPage(
      GetMyItemOrderPageRequest request) {
    // 1) 판매자 조회

    // 2) 나의 판매 상품 주문 페이지 요청
    PageResult<Order> myProductOrderPageResult =
        orderQueryService.getMyItemSummaryPage(
            GetMyProductOrderPageQuery.of(
                request.getSub(),
                request.getStatus(),
                toOrderTypes(request.getOrderTypeCodes()),
                request.getPageRequest()));

    // 3) 최종 응답
    return myProductOrderPageResult.mapItems(
        GetOrderApplicationServiceImplV1::toGetMyItemOrderResponse);
  }

  private static GetMyOrderResponse toGetMyOrderResponse(Order order) {
    return GetMyOrderResponse.of(
        order.getId(),
        order.getOrderType() == null ? null : order.getOrderType().getCode(),
        order.getTargetId(),
        order.getItemName(),
        order.getStatus() == null ? null : order.getStatus().getCode(),
        order.getQuantity(),
        order.getPrice() == null ? null : order.getPrice().longValueExact(),
        isoInstant(order.getCreatedAt()),
        cancelReasonDisplay(order.getCancelReason()),
        isoInstant(order.getCancelledAt()),
        isoInstant(order.getPaidAt()),
        order.getTotalPrice(),
        order.getPaymentProvider(),
        order.getPaymentMethod(),
        order.getItemOwnerNickname(),
        order.getItemCoverImageKey());
  }

  private static GetMyItemOrderResponse toGetMyItemOrderResponse(Order order) {
    return GetMyItemOrderResponse.of(
        order.getId(),
        order.getOrderType() == null ? null : order.getOrderType().getCode(),
        order.getTargetId(),
        order.getStatus() == null ? null : order.getStatus().getCode(),
        order.getQuantity(),
        isoInstant(order.getCreatedAt()),
        cancelReasonDisplay(order.getCancelReason()),
        isoInstant(order.getCancelledAt()),
        isoInstant(order.getPaidAt()),
        order.getTotalPrice(),
        order.getPaymentProvider(),
        order.getPaymentMethod(),
        order.getItemOwnerNickname(),
        order.getItemCoverImageKey());
  }

  private static List<OrderType> toOrderTypes(List<String> rawTypes) {
    if (rawTypes == null || rawTypes.isEmpty()) {
      return null;
    }

    List<OrderType> orderTypes =
        rawTypes.stream()
            .map(OrderType::findByCodeOrName)
            .filter(Optional::isPresent)
            .map(Optional::get)
            .toList();

    return orderTypes.isEmpty() ? null : orderTypes;
  }

  private static String isoInstant(Instant instant) {
    return instant == null ? null : instant.toString();
  }

  private static String cancelReasonDisplay(OrderTerminationReason cancelReason) {
    return cancelReason == null ? null : cancelReason.display();
  }
}

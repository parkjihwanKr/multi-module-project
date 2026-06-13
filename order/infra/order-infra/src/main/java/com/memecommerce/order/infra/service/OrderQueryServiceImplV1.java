package com.memecommerce.order.infra.service;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.domain.OrderAssert;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.repository.OrderQueryRepositoryV1;
import com.memecommerce.order.port.service.OrderQueryServiceV1;
import com.memecommerce.order.port.usecase.query.GetMyOrderPageQuery;
import com.memecommerce.order.port.usecase.query.GetMyProductOrderPageQuery;
import com.memecommerce.order.port.usecase.query.GetValidOrderQuery;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderQueryServiceImplV1 implements OrderQueryServiceV1 {

  private final OrderQueryRepositoryV1 orderQueryRepository;

  @Override
  public Optional<Order> findPendingOrderByProductIdAndOrderedSub(String productId, String orderedSub) {
    Optional<Order> orderOpt = orderQueryRepository.existingOrderOpt(productId, orderedSub);
    boolean existingPaymentPending =
        orderOpt.isPresent() && orderOpt.get().getStatus().equals(OrderStatus.PAYMENT_PENDING);
    return existingPaymentPending ? orderOpt : Optional.empty();
  }

  @Override
  public Order getPrepareOrderByIdAndOrderedSub(String id, String orderedSub) {
    Order order = getById(id);
    if (!order.getOrderedSub().equals(orderedSub)) {
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDERED_SUB);
    }
    OrderAssert.assertPrepareIdempotencyKey(order.getIdempotencyKey());
    return order;
  }

  @Override
  public Order getPayableOrderByIdAndIdempotencyKey(String orderId, String idempotencyKey) {
    Order order = getById(orderId);
    if (!OrderStatus.isAllowedPaid(order.getStatus())) {
      throw new OrderCustomException(OrderExceptionCode.ALLOWED_PRODUCT_STATUS_PREPARE);
    }
    if (!order.getIdempotencyKey().equals(idempotencyKey)) {
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDER_KEY);
    }
    return order;
  }

  @Override
  public Order getById(String id) {
    return orderQueryRepository.findById(id).orElseThrow(
        () -> new OrderCustomException(OrderExceptionCode.NOT_FOUND));
  }

  @Override
  public Order getOwnedPayableOrder(GetValidOrderQuery query) {
    Order order = getPayableOrderByIdAndIdempotencyKey(query.getOrderId(), query.getIdempotencyKey());
    if (!order.getOrderedSub().equals(query.getOrderSub())) {
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDERED_SUB);
    }
    return order;
  }

  @Override
  public Order getRefundingOrderById(String id) {
    Order order = getById(id);
    if (!OrderStatus.isRefundingStatus(order.getStatus())) {
      throw new OrderCustomException(
          OrderExceptionCode.NOT_MATCH_STATUS,
          "wanted status : "
              + OrderStatus.REFUNDED.getCode()
              + " request status : "
              + order.getStatus().getCode());
    }
    return order;
  }

  @Override
  public PageResult<Order> getMyItemSummaryPage(GetMyProductOrderPageQuery query) {
    PageRequest pageRequest = query.getPageRequest();
    PageRequest normalizedPageRequest =
        PageRequest.of(pageRequest.clampSizeMax100(1), pageRequest.getCursor());

    return orderQueryRepository.findMyProductOrderPage(
        query.getProductOwnerSub(),
        query.getStatus(),
        query.getOrderTypes(),
        normalizedPageRequest);
  }

  @Override
  public PageResult<Order> getMyOrderPage(GetMyOrderPageQuery query) {
    PageRequest pageRequest = query.getPageRequest();
    PageRequest normalizedPageRequest =
        PageRequest.of(pageRequest.clampSizeMax100(1), pageRequest.getCursor());

    return orderQueryRepository.findMyOrderPage(
        query.getOrderedSub(), query.getStatus(), query.getOrderTypes(), normalizedPageRequest);
  }

  @Override
  public Order getByIdemKey(String idemKey) {
    return orderQueryRepository.findByIdempotencyKey(idemKey)
        .orElseThrow(()-> new OrderCustomException(OrderExceptionCode.NOT_FOUND));
  }
}

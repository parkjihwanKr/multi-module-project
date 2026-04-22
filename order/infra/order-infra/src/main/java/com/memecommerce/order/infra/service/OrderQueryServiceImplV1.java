package com.memecommerce.order.infra.service;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.repository.OrderQueryRepositoryV1;
import com.memecommerce.order.port.service.OrderQueryServiceV1;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderQueryServiceImplV1 implements OrderQueryServiceV1 {

  private final OrderQueryRepositoryV1 orderQueryRepository;
  @Override
  public Optional<Order> findPrepareByProductIdAndSub(
      String productId, String orderedSub) {
    // 여기 안에 검증이 있음.
    return orderQueryRepository.existingOrderOpt(productId, orderedSub);
    //    boolean b = orderOpt.isPresent()
    //        && orderOpt.get().getStatus().equals(OrderStatus.PAYMENT_PENDING);
    //    return orderOpt;
  }

  @Override
  public Optional<Order> findExistingPaymentPendingOrder(String productId, String orderedSub) {
    Optional<Order> orderOpt
        = orderQueryRepository.existingOrderOpt(productId, orderedSub);
    boolean b = orderOpt.isPresent()
        && orderOpt.get().getStatus().equals(OrderStatus.PAYMENT_PENDING);
    return b ? orderOpt : Optional.empty();
  }

  @Override
  public Order findByIdAndSub(String id, String sub){
    Order order = findById(id);
    if (!order.getOrderedSub().equals(sub))
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDERED_SUB);
    validIdemKey(order.getIdempotencyKey());
    return order;
  }

  @Override
  public Order findById(String id){
    return orderQueryRepository.findById(id).orElseThrow(
        ()-> new OrderCustomException(OrderExceptionCode.NOT_FOUND));
  }

  @Override
  public Order findUnCompletedExceptPrepare(String id, String idempotencyKey, String sub) {
    Order order = findById(id);
    if (!order.getOrderedSub().equals(sub))
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDERED_SUB);
    if (!order.getIdempotencyKey().equals(idempotencyKey))
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_IDEMPOTENCY_KEY);
    if(!OrderStatus.isUncompleted(order.getStatus()))
      throw new OrderCustomException(OrderExceptionCode.ALLOWED_PRODUCT_STATUS_COMPLETED);
    return order;
  }

  @Override
  public Order findRefundingOrderById(String id) {
    Order order = findById(id);
    if(!OrderStatus.isRefundingStatus(order.getStatus()))
      throw new OrderCustomException(
          OrderExceptionCode.NOT_MATCH_STATUS,
          "wanted status : " + OrderStatus.REFUNDED.getCode() +
              " request status : " + order.getStatus().getCode());
    return order;
  }

  // 확장 가능성 존재
  private void validIdemKey(String idemKey){
    final String PREFIX_CHECKOUT = "CHECK_OUT";
    if (idemKey == null || idemKey.isBlank())
      throw new IllegalArgumentException("idempotencyKey is blank");

    int idx = idemKey.indexOf('#');
    if (idx <= 0) // 0이면 "#xxx" (prefix 없음), -1이면 구분자 없음
      throw new IllegalArgumentException("idempotencyKey must be like PREFIX#<key>");

    String prefix = idemKey.substring(0, idx);

    if (!PREFIX_CHECKOUT.equals(prefix))
      throw new IllegalArgumentException("invalid idempotencyKey prefix: " + prefix);

    String rest = idemKey.substring(idx + 1);
    if (rest.isBlank())
      throw new IllegalArgumentException("idempotencyKey suffix is blank");
  }
}

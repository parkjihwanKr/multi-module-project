package com.memecommerce.order.infra.service;

import com.memecommerce.order.domain.converter.OrderCreateSpec;
import com.memecommerce.order.domain.converter.OrderPaidMessageSpec;
import com.memecommerce.order.domain.converter.OrderPaymentSpec;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.domain.factory.OrderFactory;
import com.memecommerce.order.port.factory.OrderMessageFactoryV1;
import com.memecommerce.order.port.repository.OrderRepositoryV1;
import com.memecommerce.order.port.service.OrderQueueServiceV1;
import com.memecommerce.order.port.service.OrderServiceV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderServiceImplV1 implements OrderServiceV1 {
  private final OrderFactory orderFactory;
  private final OrderMessageFactoryV1 orderMessageFactory;
  private final OrderQueueServiceV1 orderQueueService;
  private final OrderRepositoryV1 orderRepository;

  @Override
  public Order prepare(String productId){
    Order order = orderFactory.from(productId);
    orderRepository.prepare(order);
    return order;
  }

  @Override
  public Order createOne(OrderCreateSpec spec) {
    // 1) 주문 조립
    Order saveOrder
        = orderRepository.findByIdempotencyKey(spec.getIdempotencyKey()).orElseThrow(
        ()-> new OrderCustomException(OrderExceptionCode.NOT_FOUND));

    // 2) spec id, key vs ddb id, key 비교
    if(!saveOrder.getId().equals(spec.getId()))
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDER_ID);
    if(!saveOrder.getIdempotencyKey().equals(spec.getIdempotencyKey()))
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDER_KEY);

    // 3) ddb 저장
    Order completed = orderFactory.from(saveOrder, spec);
    orderRepository.updateOnCreate(completed);

    // 4) order-queue sqs 발송
    orderQueueService.publish(
        orderMessageFactory.toOrderEventMessageSpec(completed));

    // 5) order 반환
    return completed;
  }

  @Override
  public Order findByIdAndValidIdempotencyKey(String orderId, String idempotencyKey) {
    Order order = findById(orderId);
    if(!order.getIdempotencyKey().equals(idempotencyKey))
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDER_KEY);
    return order;
  }

  @Override
  public Order findById(String id) {
    return orderRepository.findById(id).orElseThrow(
        ()-> new OrderCustomException(OrderExceptionCode.NOT_FOUND));
  }

  @Override
  public void markPaid(OrderPaymentSpec spec) {
    // 1) 최신 Order 가져오기
    Order order = orderRepository.findById(spec.getOrderId()).orElseThrow(
        ()-> new OrderCustomException(OrderExceptionCode.NOT_FOUND));

    // 2) partial 생성 — 최소 필드만/새로운 객체 생성
    Order partial = orderFactory.toPaidPartial(order, spec);

    // 3) DB에 상태 반영
    Order updateOrder = orderRepository.markPaid(partial);
    OrderPaidMessageSpec orderPaidMessageSpec
        = orderMessageFactory.toOrderPaidMessageSpec(updateOrder);
    // 4) 후속 처리(SQS 이벤트 발행)
    orderQueueService.publish(orderPaidMessageSpec);
  }
}

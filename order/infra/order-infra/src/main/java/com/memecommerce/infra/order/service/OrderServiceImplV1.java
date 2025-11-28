package com.memecommerce.infra.order.service;

import com.memecommerce.order.domain.converter.OrderCreateSpec;
import com.memecommerce.order.domain.converter.OrderEventMessageSpec;
import com.memecommerce.order.domain.converter.OrderPaidMessageSpec;
import com.memecommerce.order.domain.converter.OrderPaymentSpec;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.factory.OrderFactory;
import com.memecommerce.order.domain.factory.OrderMessageFactoryV1;
import com.memecommerce.order.domain.repository.OrderRepositoryV1;
import com.memecommerce.order.domain.service.OrderQueueServiceV1;
import com.memecommerce.order.domain.service.OrderServiceV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderServiceImplV1 implements OrderServiceV1 {
  private final OrderFactory orderFactory;
  private final OrderMessageFactoryV1 orderMessageFactory;
  private final OrderQueueServiceV1 orderQueueService;
  private final OrderRepositoryV1 orderRepository;

  @Override
  public Order createOne(OrderCreateSpec spec) {
    // 1) 주문 조립
    Order order = orderFactory.from(spec);
    // 2) ddb 저장
    orderRepository.createOne(order);
    // 3) order-queue sqs 발송
    orderQueueService.publish(
        orderMessageFactory.toOrderEventMessageSpec(order));
    // 4) order 반환
    return order;
  }

  @Override
  public Order findById(String id) {
    return orderRepository.findById(id).orElseThrow(
        ()-> new IllegalArgumentException("해당 아이디와 일치하는 주문이 없습니다.")
    );
  }

  @Override
  public void markPaid(OrderPaymentSpec spec) {
    // 1) 최신 Order 가져오기
    Order order = orderRepository.findById(spec.getOrderId()).orElseThrow(
        ()-> new IllegalArgumentException("존재하지 않는 주문 내역입니다."));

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

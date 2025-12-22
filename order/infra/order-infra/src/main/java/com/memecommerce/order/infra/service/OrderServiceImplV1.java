package com.memecommerce.order.infra.service;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.domain.factory.OrderFactory;
import com.memecommerce.order.infra.exception.OrderQueuePublishException;
import com.memecommerce.order.port.dto.PrepareOrderResult;
import com.memecommerce.order.port.factory.OrderMessageFactoryV1;
import com.memecommerce.order.port.repository.OrderRepositoryV1;
import com.memecommerce.order.port.service.OrderQueueServiceV1;
import com.memecommerce.order.port.service.OrderServiceV1;
import com.memecommerce.order.port.spec.OrderMessageSpec;
import com.memecommerce.order.port.spec.OrderSpec;
import com.memecommerce.reservation.port.service.InventoryReservationServiceV1;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

@RequiredArgsConstructor
public class OrderServiceImplV1 implements OrderServiceV1 {
  private final OrderFactory orderFactory;
  private final InventoryReservationServiceV1 inventoryReservationService;
  private final OrderMessageFactoryV1 orderMessageFactory;
  private final OrderQueueServiceV1 orderQueueService;
  private final OrderRepositoryV1 orderRepository;

  @Override
  public PrepareOrderResult prepare(String productId, String orderedNickname,
      BigDecimal productPrice, Long orderedProductQuantity) {
    return prepare(
        productId, orderedNickname, false,
        productPrice, orderedProductQuantity);
  }

  @Override
  public PrepareOrderResult prepare(
      String productId, String orderedNickname, boolean overwriteExisting,
      BigDecimal productPrice, Long orderedProductQuantity) {

    Optional<Order> existingOrderOpt =
        orderRepository.existingOrderOpt(productId, orderedNickname);

    // 1) 기존 PREPARE 주문 O + overwrite=false → 그대로 알려주고 모달 띄우기 용
    if (existingOrderOpt.isPresent() && !overwriteExisting) {
      return new PrepareOrderResult(existingOrderOpt.get(), true);
    }

    // 2) 기존 PREPARE 주문 O + overwrite=true → updateOnCreate로 갱신
    if (existingOrderOpt.isPresent() && overwriteExisting) {
      Order existing = existingOrderOpt.get();

      // newPrice, newQauntity
      Order toUpdate = orderFactory.overwriteOnPrepare(
          existing, productPrice, orderedProductQuantity);

      Order updated = orderRepository.updateOnCreate(toUpdate);
      return new PrepareOrderResult(updated, true);
    }

    // 3) 기존 주문 X → 새 주문 생성
    Order newOrder = orderFactory.from(
        productId, productPrice, orderedProductQuantity, orderedNickname);
    orderRepository.prepare(newOrder);
    return new PrepareOrderResult(newOrder, false);
  }


  @Override
  public Order createOne(OrderSpec.Create spec) {
    Order prepared = findByIdAndValidIdempotencyKey(
        spec.getId(), spec.getIdempotencyKey());

    inventoryReservationService.findByOrderIdHeldStatus(spec.getId());
    if (!prepared.getStatus().equals(OrderStatus.PREPARE)) {
      if (spec.getIdempotencyKey().equals(prepared.getIdempotencyKey())
          && (prepared.getStatus() == OrderStatus.COMPLETED || prepared.getStatus() == OrderStatus.PAID))
        return prepared;
      throw new OrderCustomException(OrderExceptionCode.ALLOWED_PRODUCT_STATUS_PREPARE);
    }

    Instant now = Instant.now();
    Order toUpdate = orderFactory.toPaidFromPrepare(
        prepared, spec.getTotalPrice(), spec.getQuantity(),
        spec.getPaymentKey(), spec.getPaymentProvider(),
        spec.getPaymentMethod(), now, now);

    try {
      orderRepository.updateOnCreate(toUpdate);
      orderQueueService.publish(
          orderMessageFactory.toOrderPaidMessageSpec(toUpdate));
      return toUpdate;
    } catch (ConditionalCheckFailedException e) {
      Order cur = orderRepository.findById(spec.getId()).orElse(null);
      if (cur != null) {
        System.out.println(
            "[COND-FAIL-DEBUG] after failure: id={"+cur.getId()+"}, "
                + "status={"+cur.getStatus()+"},"
                + " idemKeyCur={"+cur.getIdempotencyKey()+"},"
                + " idemKeySpec={"+spec.getIdempotencyKey()+"}");
      } else {
        System.out.println("[COND-FAIL-DEBUG] after failure:"
            + " order not found id={"+spec.getId()+"}");
      }

      if (cur != null
          && spec.getIdempotencyKey().equals(cur.getIdempotencyKey())
          && (cur.getStatus() == OrderStatus.COMPLETED
          || cur.getStatus() == OrderStatus.PAID)) {
        return cur;
      }
      throw e;
    }
  }

  @Override
  public Order findByIdAndValidIdempotencyKey(String orderId, String idempotencyKey) {
    Order order = findById(orderId);
    if(!OrderStatus.isAllowedPaid(order.getStatus()))
      throw new OrderCustomException(OrderExceptionCode.ALLOWED_PRODUCT_STATUS_PREPARE);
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
  public void markPaid(OrderSpec.Payment spec) {
    // 1) 최신 Order 가져오기
    Order order = orderRepository.findById(spec.getOrderId()).orElseThrow(
        ()-> new OrderCustomException(OrderExceptionCode.NOT_FOUND));

    // 2) partial 생성 — 최소 필드만/새로운 객체 생성
    Order partial = orderFactory.toPaidPartial(order, Instant.now());

    // 3) DB에 상태 반영
    Order updateOrder = orderRepository.markPaid(partial);
    OrderMessageSpec.Paid orderPaidMessageSpec
        = orderMessageFactory.toOrderPaidMessageSpec(updateOrder);

    // 4) 후속 처리(SQS 이벤트 발행)
    orderQueueService.publish(orderPaidMessageSpec);
  }

  @Override
  public void markCancelled(String id, String reason) {
    // 1) 최신 Order 가져오기
    Order order = orderRepository.findById(id).orElseThrow(
        () -> new OrderCustomException(OrderExceptionCode.NOT_FOUND));

    // 2) 이미 취소/완료 상태라면 멱등 처리 (그냥 반환)
    if (!OrderStatus.isAllowedCancelled(order.getStatus())) return;

    // 3) partial 생성 — 최소 필드만/새로운 객체 생성
    /*Order current, String cancelReason, Instant cancelledAt, Instant now*/
    Instant now = Instant.now();
    Order partial = orderFactory.toCancelledPartial(
        order, reason, now, now);

    // 4) DB에 상태 반영 (조건부 업데이트)
    Order updated = orderRepository.markCancelled(partial);

    // 5) (선택) 후속 처리: 주문 취소 이벤트 발행이 필요하다면
    OrderMessageSpec.Cancelled spec
        = orderMessageFactory.toOrderCancelledMessageSpec(updated, reason);
    try {
      orderQueueService.publish(spec);
    }catch (OrderQueuePublishException e){
      throw new OrderQueuePublishException(e.getMessage(), e.getCause());
    }
  }

  @Override
  public Order cancelOne(OrderSpec.Cancel spec) {
    // 0) id, idempotencyKey 검증
    Order completedOrder
        = findByIdAndValidIdempotencyKey(spec.getId(), spec.getIdempotencyKey());

    // 1) 주문 조회 및 공통화 검증(idempotencyKey, id)
    Order currentOrder
        = findOrderAndEqualToIdempotencyKey(spec.getId(), spec.getIdempotencyKey());
    if(OrderStatus.isTerminal(currentOrder.getStatus()))
      throw new OrderCustomException(OrderExceptionCode.ALLOWED_PRODUCT_STATUS_COMPLETED);

    // 2) partial 생성 — 최소 필드만/새로운 객체 생성
    Instant now = Instant.now();
    Order partial = orderFactory.toCancelledPartial(
        completedOrder, spec.getReason(), now, now);

    // 3) DB에 상태 반영 (조건부 업데이트)
    Order updated = orderRepository.markCancelled(partial);

    // 4) 주문 취소 이벤트 발행
    OrderMessageSpec.Cancelled cancelledMessageSpec
        = orderMessageFactory.toOrderCancelledMessageSpec(updated, spec.getReason());
    try {
      orderQueueService.publish(cancelledMessageSpec);
    }catch (OrderQueuePublishException e){
      throw new OrderQueuePublishException(e.getMessage(), e.getCause());
    }
    return updated;
  }

  @Override
  public PageResult<Order> getMyOrderPage(
      String orderedNickname, String status, PageRequest pageRequest) {

    // 1) orderedNickname, pageRequest 검증
    DomainAssert.requireNonBlank("orderedNickname", orderedNickname);
    DomainAssert.requireNonNull("pageRequest", pageRequest);

    // 2) size clamp
    int size = pageRequest.clampSizeMax100(1);
 
    // 3) status 정규화/검증: (저장값이 enum name() 기준이라고 가정)
    String normalizedStatus = null;
    if (status != null && !status.isBlank()) {
      try {
        normalizedStatus
            = OrderStatus.valueOf(status.trim().toUpperCase()).name();
      } catch (IllegalArgumentException e) {
        throw new OrderCustomException(
            OrderExceptionCode.INVALID_STATUS, "invalid status: " + status);
      }
    }

    PageRequest normalized = PageRequest.builder()
        .size(size)
        .cursor(pageRequest.getCursor()) // 그대로 사용
        .build();

    return orderRepository.findMyOrderPage(
        orderedNickname.trim(), normalizedStatus, normalized);
  }

  private Order findOrderAndEqualToIdempotencyKey(String id, String idempotencyKey){
    Order currentOrder
        = orderRepository.findByIdempotencyKey(idempotencyKey).orElseThrow(
        ()-> new OrderCustomException(OrderExceptionCode.NOT_FOUND));

    // 2) spec id, key vs ddb id, key 비교
    if(!currentOrder.getId().equals(id))
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDER_ID);
    if(!currentOrder.getIdempotencyKey().equals(idempotencyKey))
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDER_KEY);
    return currentOrder;
  }
}

package com.memecommerce.order.infra.service;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.domain.factory.OrderFactory;
import com.memecommerce.order.domain.spec.OrderSpec;
import com.memecommerce.order.port.dto.PrepareOrderPortResult;
import com.memecommerce.order.port.repository.OrderRepositoryV1;
import com.memecommerce.order.port.service.OrderServiceV1;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

@RequiredArgsConstructor
public class OrderServiceImplV1 implements OrderServiceV1 {
  private final OrderFactory orderFactory;
  // private final InventoryReservationServiceV1 inventoryReservationService;
  private final OrderRepositoryV1 orderRepository;

  @Override
  public PrepareOrderPortResult prepare(OrderSpec.Prepare spec) {
    Optional<Order> existingOrderOpt =
        orderRepository.existingOrderOpt(spec.getProductId(), spec.getOrderedSub());

    // 1) 기존 PREPARE 주문 + overwrite=false / 그대로 알려주고 모달 띄우기 용
    if (existingOrderOpt.isPresent() && !spec.getOverwriteExisting())
      return PrepareOrderPortResult.from(existingOrderOpt.get(), true);

    // 2) 기존 PREPARE 주문 O + overwrite=true → updateOnCreate로 갱신
    if (existingOrderOpt.isPresent() && spec.getOverwriteExisting()) {
      Order existing = existingOrderOpt.get();

      // newPrice, newQauntity
      Order toUpdate = orderFactory.overwriteOnPrepare(
          existing, spec.getPrice(), spec.getQuantity(), spec.getRecipientName(),
          spec.getRecipientAddress(), spec.getRecipientPhoneNumber(), spec.getShippingMemo());

      Order updated = orderRepository.updateOnCreate(toUpdate);
      return PrepareOrderPortResult.from(updated, true);
    }

    // 3) 새 주문 생성
    Order newOrder = orderFactory.from(
        spec.getProductId(), spec.getPrice(), spec.getQuantity(), spec.getOrderedSub());
    orderRepository.prepare(newOrder);
    return PrepareOrderPortResult.from(newOrder, false);
  }

  @Override
  public Order createOne(OrderSpec.Create spec) {
    // 1) id + idempotencyKey 검증 + PREPARE 주문 로딩
    Order prepared = findByIdAndValidIdempotencyKey(
        spec.getId(), spec.getIdempotencyKey());

    // 2) 재고 예약 상태 확인 (HELD 아니면 예외)
    // inventoryReservationService.findByIdHeldStatus(spec.getId());

    // 3) 현재 상태가 PREPARE 가 아니면, 멱등성 / 상태 검증
    if (!prepared.getStatus().equals(OrderStatus.PREPARE)) {
      if (spec.getIdempotencyKey().equals(prepared.getIdempotencyKey())
          && (prepared.getStatus() == OrderStatus.COMPLETED
          || prepared.getStatus() == OrderStatus.PAID)) {
        // 이미 동일 idempotencyKey 로 COMPLETED/PAID 까지 간 주문이면 멱등 성공 처리
        return prepared;
      }
      // 그 외 상태면 잘못된 흐름
      throw new OrderCustomException(OrderExceptionCode.ALLOWED_PRODUCT_STATUS_PREPARE);
    }

    // 4) PREPARE → PAID 전환용 Order 조립
    Order toUpdate = orderFactory.toPaidFromPrepare(
        prepared, spec.getTotalPrice(), spec.getQuantity(),
        spec.getPaymentKey(), spec.getPaymentProvider(),
        spec.getPaymentMethod());

    try {
      // 5) PREPARE/CANCELLED → PAID 전환은 markPaid 사용
      Order updated = orderRepository.markPaid(toUpdate);

      // 6) SQS 발행 (OrderPaid 이벤트)
      // orderQueueService.publish(
      //    orderMessageFactory.toOrderPaidMessageSpec(updated));

      return updated;

    } catch (ConditionalCheckFailedException e) {
      // 7) 조건 실패 시 멱등성 재검사
      Order cur = orderRepository.findById(spec.getId()).orElse(null);
      if (cur != null
          && spec.getIdempotencyKey().equals(cur.getIdempotencyKey())
          && (cur.getStatus() == OrderStatus.COMPLETED
          || cur.getStatus() == OrderStatus.PAID)) {
        // 이미 다른 요청이 먼저 PAID/COMPLETED 로 만들었으면 멱등 성공으로 간주
        return cur;
      }
      // 그 외에는 진짜 충돌이므로 그대로 예외 전파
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
  public Order findByIdAndSub(String id, String sub){
    Order order = findById(id);
    if (!order.getOrderedSub().equals(sub))
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDERED_SUB);
    return order;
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
    // OrderMessageSpec.Paid orderPaidMessageSpec
    //     = orderMessageFactory.toOrderPaidMessageSpec(updateOrder);

    // 4) 후속 처리(SQS 이벤트 발행)
    // orderQueueService.publish();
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
    // OrderMessageSpec.Cancelled spec
    //     = orderMessageFactory.toOrderCancelledMessageSpec(updated, reason);
    // orderQueueService.publish(spec);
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
//    OrderMessageSpec.Cancelled cancelledMessageSpec
//        = orderMessageFactory.toOrderCancelledMessageSpec(updated, spec.getReason());
//    orderQueueService.publish(cancelledMessageSpec);
    return updated;
  }

  @Override
  public PageResult<Order> getMyOrderPage(
      String orderedSub, String status, PageRequest pageRequest) {
    // 1) 인자 검증
    DomainAssert.requireNonBlank("orderedSub", orderedSub);
    DomainAssert.requireNonNull("pageRequest", pageRequest);

    // 2) 정규화
    String normalizedSub = orderedSub.trim();
    int clampedSize = pageRequest.clampSizeMax100(1);
    String normalizedStatus = normalizeStatusOrNull(status);

    PageRequest normalizedPageRequest
        = PageRequest.of(clampedSize, pageRequest.getCursor());

    // 3) 저장소 위임
    return orderRepository.findMyOrderPage(
        normalizedSub, normalizedStatus, normalizedPageRequest);
  }

  @Override
  public void softDeleteOrRestore(String orderId, String sub, boolean isDeleted) {
    // 1) 삭제하려는 주문이 존재하는지?
    Order order = findById(orderId);

    // 2) 주문 요청자와 주문한 사람이 일치하는지?
    // 이미 삭제/복구된 상태인 주문을 똑같은 요청을 하였는지?
    // 상태가 완료된 상태인지?
    if(!order.getOrderedSub().equals(sub))
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDERED_SUB);
    if(order.getIsDeleted().equals(isDeleted))
      throw new OrderCustomException(OrderExceptionCode.SAME_REQUEST_FLAG);
    if(!OrderStatus.isDeletedStatus(order.getStatus()))
      throw new OrderCustomException(OrderExceptionCode.UNCOMPLETED_STATUS);

    Order partial = orderFactory.toSoftDeleted(order, isDeleted);

    // 3) 검증을 마친 주문은 isDeleted 필드를 update
    orderRepository.markDeleted(partial);
  }

  @Override
  public PageResult<Order> getMyProductOrderPage(
      String productOwnerSub, String status, PageRequest pageRequest) {
    // 1) 인자 검증
    DomainAssert.requireNonBlank("productOwnerSub", productOwnerSub);
    DomainAssert.requireNonNull("pageRequest", pageRequest);

    // 2) 정규화
    String normalizedSub = productOwnerSub.trim();
    int clampedSize = pageRequest.clampSizeMax100(1);
    String normalizedStatus = normalizeStatusOrNull(status);

    PageRequest normalizedPageRequest
        = PageRequest.of(clampedSize, pageRequest.getCursor());

    // 3) 저장소 위임
    return orderRepository.findMyProductOrderPage(
        normalizedSub, normalizedStatus, normalizedPageRequest);
  }

  @Override
  public Optional<Order> getOrderOpt(String productId, String orderedSub) {
    return orderRepository.existingOrderOpt(productId, orderedSub);
//    if(orderOpt.isPresent())
//      orderOpt.get().getStatus().
  }

  @Override
  public Optional<Order> findPrepareByProductIdAndSub(String productId, String orderedSub) {
    Optional<Order> orderOpt = getOrderOpt(productId, orderedSub);
    if(orderOpt.isPresent() && orderOpt.get().getStatus().equals(OrderStatus.PREPARE))
      return orderOpt;
    return Optional.empty();
  }

  @Override
  public Optional<Order> getPrepareOrderOpt(String orderId) {
    Optional<Order> orderOpt = orderRepository.findById(orderId);
    if(orderOpt.isPresent() && orderOpt.get().getStatus().equals(OrderStatus.PREPARE))
      return orderOpt;
    return Optional.empty();
  }

  @Override
  public Order getPrepareOrderById(String orderId, String orderSub) {
    // 1) 주문 찾기
    Order order = orderRepository.findById(orderId).orElseThrow(
        () -> new OrderCustomException(OrderExceptionCode.NOT_FOUND));

    // 2) 미완성 상태의 주문인지 확인 : PREPARE
    if (!OrderStatus.isPrepare(order.getStatus()))
      throw new OrderCustomException(OrderExceptionCode.ALLOWED_PRODUCT_STATUS_PREPARE);

    // 3) 특정 유저가 주문한 것이 맞는지도 확인
    if (order.getOrderedSub().equals(orderSub))
      return order;
    throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDERED_SUB);
  }

  @Override
  public Order findValidOrder(
      String orderId, String idempotencyKey, String orderSub) {
    Order order = findByIdAndValidIdempotencyKey(orderId, idempotencyKey);
    if (!order.getOrderedSub().equals(orderSub))
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDERED_SUB);
    return order;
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

  private String normalizeStatusOrNull(String rawStatus) {
    if (rawStatus == null) return null;

    String trimmed = rawStatus.trim();
    if (trimmed.isEmpty()) return null;

    try {
      // 저장값이 enum name() 기준이라면 name() 사용
      // 만약 DDB에 getCode()로 저장 중이면 .getCode()로 바꾸면 됨
      return OrderStatus.valueOf(trimmed.toUpperCase()).name();
    } catch (IllegalArgumentException e) {
      throw new OrderCustomException(
          OrderExceptionCode.INVALID_STATUS,
          "invalid status: " + rawStatus
      );
    }
  }
}

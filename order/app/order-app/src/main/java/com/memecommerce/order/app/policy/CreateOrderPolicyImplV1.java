package com.memecommerce.order.app.policy;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.order.app.plan.CreateOrderPlan;
import com.memecommerce.order.app.usecase.command.CreateOrderCommand;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.usecase.command.CreateTxnCommand;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.reservation.port.service.InventoryReservationServiceV1;
import java.time.Duration;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CreateOrderPolicyImplV1 implements CreateOrderPolicyV1 {

  private static final Duration REUSE_MIN_REMAINING = Duration.ofSeconds(30);

  private final InventoryReservationServiceV1 inventoryReservationService;

  @Override
  public CreateOrderPlan plan(
      CreateOrderCommand cmd, ProductSnapshot snapshot, Optional<Order> existingOrderOpt) {

    DomainAssert.requireNonNull("cmd", cmd);
    DomainAssert.requireNonNull("snapshot", snapshot);

    // 0) 기본 파라미터 검증(정책 관점)
    DomainAssert.requireNonBlank("orderedSub", cmd.getOrderedSub());
    DomainAssert.requireNonBlank("productId", cmd.getProductId());
    DomainAssert.requireNonBlank("orderId", cmd.getId());
    DomainAssert.requireNonBlank("idempotencyKey", cmd.getIdempotencyKey());
    DomainAssert.requireNonBlank("paymentKey", cmd.getPaymentKey());
    DomainAssert.requireNonNull("quantity", cmd.getQuantity());
    if (cmd.getQuantity() <= 0)
      throw new OrderCustomException(OrderExceptionCode.QUANTITY_IS_POSITIVE);

    // 1) "현재 사용자/상품" 관점 PREPARE가 있다면, 반드시 그 orderId로만 create 가능
    //    (overwrite로 새 PREPARE를 만들었는데 옛 orderId로 create 들어오는 케이스 방지)
    if (existingOrderOpt.isPresent()) {
      Order existing = existingOrderOpt.get();
      if (!existing.getId().equals(cmd.getId())) {
        throw new OrderCustomException(OrderExceptionCode.CONFLICT);
      }
    }

    // 2) Hold TTL 여유 검증(최소 30초 남아있어야 create 진행)
    //    - consume/txn 사이 TTL 경계 실패 UX를 줄임
    inventoryReservationService.assertReusableTtl(
        cmd.getId(), cmd.getProductId(), REUSE_MIN_REMAINING);

    // 3) 최종 트랜잭션 명세(포트 커맨드) 조립
    CreateTxnCommand txn = CreateTxnCommand.builder()
        .orderId(cmd.getId())
        .productId(cmd.getProductId())
        .quantity(cmd.getQuantity())
        .orderedSub(cmd.getOrderedSub())
        .idempotencyKey(cmd.getIdempotencyKey())
        .paymentKey(cmd.getPaymentKey())
        .paymentProvider(cmd.getPaymentProvider())
        .paymentMethod(cmd.getPaymentMethod())
        .build();

    return CreateOrderPlan.from(txn, false);
  }
}


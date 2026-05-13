package com.memecommerce.order.app.policy.patch;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.order.app.plan.PatchOrderPlan;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.usecase.general.request.PatchOrderRequest;
import com.memecommerce.order.port.usecase.txn.command.PatchTxnCommand;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
/** 수정 요청을 상태별 정책에 따라 트랜잭션 명세로 변환한다. */
public class PatchOrderPolicyImplV1 implements PatchOrderPolicyV1 {

  // private static final Duration REUSE_MIN_REMAINING = Duration.ofSeconds(30);

  // private final InventoryReservationOutboundPortV1 inventoryReservationOutboundPort;

  @Override
  public PatchOrderPlan plan(PatchOrderRequest command, Order order, ProductSnapshot productSnapshot) {
    DomainAssert.requireNonNull("command", command);
    DomainAssert.requireNonNull("order", order);
    DomainAssert.requireNonNull("productSnapshot", productSnapshot);

    // 0) 기본 파라미터 검증(정책 관점)
    DomainAssert.requireNonBlank("orderedSub", command.getOrderedSub());
    DomainAssert.requireNonBlank("orderId", command.getId());
    DomainAssert.requireNonBlank("idempotencyKey", command.getIdempotencyKey());
    DomainAssert.requireNonNull("quantity", command.getQuantity());
    DomainAssert.requireNonBlank("paymentKey", command.getPaymentKey());
    DomainAssert.requireNonNull("amount", command.getAmount());

    // productId는 'order'가 기준.
    // command.productId가 들어오면 정합성 검증용으로만 사용.
    if (command.getProductId() != null && !command.getProductId().isBlank()) {
      if (!order.getProductId().equals(command.getProductId())) {
        throw new OrderCustomException(OrderExceptionCode.CONFLICT);
      }
    }
    if (!order.getQuantity().equals(command.getQuantity())) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
    BigDecimal expectedAmount = productSnapshot.getPrice().multiply(BigDecimal.valueOf(order.getQuantity()));
    if (expectedAmount.compareTo(BigDecimal.valueOf(command.getAmount())) != 0) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }

    // 1) 상태별 분기
    switch (order.getStatus()) {

      case PREPARE, PAYMENT_PENDING -> {
        // PREPARE: 결제 미완료 -> TTL 여유만 있으면 수정 허용
        // inventoryReservationOutboundPort.assertReusableTtl(
        //     command.getId(), order.getProductId()/*, REUSE_MIN_REMAINING*/);

        PatchTxnCommand txn = PatchTxnCommand.of(
            command.getId(),
            order.getProductId(),
            command.getQuantity(),
            command.getOrderedSub(),
            command.getIdempotencyKey(),
            order.getVer(),
            // PREPARE에서 결제 필드는 null일 수 있음(허용)
            command.getPaymentKey(),
            command.getPaymentProvider(),
            command.getPaymentMethod(),
            command.getAmount(),
            command.getCurrency()
        );

        return PatchOrderPlan.from(txn);
      }

//      case PAID -> {
//        // PAID: "수정"이 아니라 사실상 "환불/취소 프로세스"로 전환
//        // -> 트랜잭션에서 REFUND_PROCESSING으로 전이 + refundOutbox 기록
//        requireRefundFields(command);
//
//        RefundOutboxCommand refund = RefundOutboxCommand.ofFull(
//            command.getId(),
//            command.getOrderedSub(),
//            command.getPaymentKey(),
//            command.getPaymentProvider(),
//            command.getPaymentMethod(),
//            command.getIdempotencyKey(),
//            "Order updated after paid: full refund required",
//            Instant.now()
//        );
//
//        PatchTxnCommand txn = PatchTxnCommand.ofRefund(
//            command.getId(),
//            order.getProductId(),
//            command.getQuantity(),
//            command.getOrderedSub(),
//            command.getIdempotencyKey(),
//            command.getPaymentKey(),
//            command.getPaymentProvider(),
//            command.getPaymentMethod(),
//            command.getAmount(),
//            command.getCurrency(),
//            refund
//        );
//
//        return PatchOrderPlan.from(txn);
//      }
//
//      case SHIPPING -> {
//        // SHIPPING: 내부 규정에 따른 부분 환불(예: 70%)
//        requireRefundFields(command);
//
//        RefundOutboxCommand refund = RefundOutboxCommand.ofPartial(
//            70,
//            command.getId(),
//            command.getOrderedSub(),
//            command.getPaymentKey(),
//            command.getPaymentProvider(),
//            command.getPaymentMethod(),
//            command.getIdempotencyKey(),
//            "Order updated during shipping: partial refund policy",
//            Instant.now()
//        );
//
//        PatchTxnCommand txn = PatchTxnCommand.ofRefund(
//            command.getId(),
//            order.getProductId(),
//            command.getQuantity(),
//            command.getOrderedSub(),
//            command.getIdempotencyKey(),
//            command.getPaymentKey(),
//            command.getPaymentProvider(),
//            command.getPaymentMethod(),
//            command.getAmount(),
//            command.getCurrency(),
//            refund
//        );
//
//        return PatchOrderPlan.from(txn);
//      }

      case PAID, SHIPPING, CANCELLED, COMPLETED, REFUNDED, REJECTED -> {
        throw new OrderCustomException(OrderExceptionCode.NOT_ALLOWED_TO_UPDATE_ORDER);
      }

      default -> throw new OrderCustomException(OrderExceptionCode.NOT_FOUND_STATUS);
    }
  }

  private static void requireRefundFields(PatchOrderRequest command) {
    DomainAssert.requireNonBlank("paymentKey", command.getPaymentKey());
    DomainAssert.requireNonBlank("paymentProvider", command.getPaymentProvider());
    DomainAssert.requireNonBlank("paymentMethod", command.getPaymentMethod());
  }
}

package com.memecommerce.order.app.policy.patch;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.order.app.plan.PatchOrderPlan;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.usecase.request.PatchOrderRequest;
import com.memecommerce.order.port.usecase.txn.command.PatchTxnCommand;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import java.math.BigDecimal;

public class PatchOrderPolicyImplV1 implements PatchOrderPolicyV1 {
  @Override
  public PatchOrderPlan plan(
      PatchOrderRequest command,
      Order order,
      ProductSnapshot productSnapshot) {
    // 1) 정책 처리에 필요한 객체 존재 여부 검증
    ValidationAssert.requireNonNull("command", command);
    ValidationAssert.requireNonNull("order", order);
    ValidationAssert.requireNonNull("productSnapshot", productSnapshot);

    // 5) 삭제된 주문 수정 차단
    if (Boolean.TRUE.equals(order.getIsDeleted())) {
      throw new OrderCustomException(OrderExceptionCode.NOT_ALLOWED_TO_UPDATE_DELETED_ORDER);
    }

    // 6) 요청 주문 id와 저장 주문 id 정합성 검증
    if (!order.getId().equals(command.getId())) {
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDER_ID);
    }

    // 7) 요청 사용자와 주문 소유자 정합성 검증
    if (!order.getOrderedSub().equals(command.getOrderedSub())) {
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDERED_SUB);
    }

    // 8) 요청 멱등성 키와 저장 주문 멱등성 키 정합성 검증
    if (!order.getIdempotencyKey().equals(command.getIdempotencyKey())) {
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_IDEMPOTENCY_KEY);
    }

    // 9) 요청 상품 id와 저장 주문 상품 id 정합성 검증
    if (!order.getProductId().equals(command.getProductId())) {
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_REQUEST_ORDER_AND_PRODUCT);
    }

    // 10) 저장 주문 상품 id와 상품 스냅샷 id 정합성 검증
    if (!order.getProductId().equals(productSnapshot.getId())) {
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_REQUEST_ORDER_AND_PRODUCT);
    }

    // 11) 요청 수량과 저장 주문 수량 정합성 검증
    if (!order.getQuantity().equals(command.getQuantity())) {
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDER_QUANTITY);
    }

    // 12) 상품 가격과 수량 기준의 예상 결제 금액 계산
    BigDecimal expectedAmount =
        productSnapshot.getPrice().multiply(BigDecimal.valueOf(order.getQuantity()));

    // 13) 요청 결제 금액과 예상 결제 금액 정합성 검증
    if (expectedAmount.compareTo(command.getTotalPrice()) != 0) {
      throw new OrderCustomException(OrderExceptionCode.NOT_EQUAL_TO_MULTIPLY_QUANTITY_AND_PRICE);
    }

    // 14) 주문 상태별 수정 가능 여부 검증
    switch (order.getStatus()) {
      case PREPARE, PAYMENT_PENDING -> {
        PatchTxnCommand txn =
            PatchTxnCommand.of(
                command.getId(),
                order.getProductId(),
                command.getQuantity(),
                command.getOrderedSub(),
                command.getIdempotencyKey(),
                order.getVer(),
                command.getPaymentKey(),
                command.getPaymentProvider(),
                command.getPaymentMethod(),
                command.getTotalPrice(),
                command.getCurrency());

        return PatchOrderPlan.from(txn);
      }

      case PAID, SHIPPING, CANCELLED, COMPLETED, REFUNDED, REJECTED -> {
        throw new OrderCustomException(OrderExceptionCode.NOT_ALLOWED_TO_UPDATE_ORDER);
      }

      default -> throw new OrderCustomException(OrderExceptionCode.NOT_FOUND_STATUS);
    }
  }
}
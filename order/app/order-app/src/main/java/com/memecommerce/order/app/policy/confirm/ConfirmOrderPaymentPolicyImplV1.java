package com.memecommerce.order.app.policy.confirm;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.order.app.plan.ConfirmOrderPaymentPlan;
import com.memecommerce.order.app.support.OrderPaymentAssert;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.payment.port.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;
import java.math.BigDecimal;
import java.util.Objects;

public class ConfirmOrderPaymentPolicyImplV1 implements ConfirmOrderPaymentPolicyV1 {

  private static final String ORDER_STATUS_PREPARE = "PREPARE";
  private static final String ORDER_STATUS_PAYMENT_PENDING = "PAYMENT_PENDING";
  private static final String PRODUCT_STATUS_ACTIVE = "ACTIVE";
  private static final String RESERVATION_STATUS_HELD = "HELD";
  private static final String PAYMENT_STATUS_PENDING = "PENDING";
  private static final String PROVIDER_STATUS_DONE = "DONE";
  private static final String PROVIDER_STATUS_FAILED = "FAILED";

  @Override
  public ConfirmOrderPaymentPlan plan(
      Order order,
      ProductSnapshot productSnapshot,
      InventoryReservationSnapshot inventoryReservationSnapshot,
      PaymentSnapshot before,
      ConfirmProviderResult providerConfirmResult
  ) {
    // 1) 결제 확정 정책에 필요한 입력값이 존재하는지 검증
    ValidationAssert.requireNonNull("order", order);
    ValidationAssert.requireNonNull("productSnapshot", productSnapshot);
    ValidationAssert.requireNonNull(
        "inventoryReservationSnapshot",
        inventoryReservationSnapshot);
    ValidationAssert.requireNonNull("before", before);
    ValidationAssert.requireNonNull("providerConfirmResult", providerConfirmResult);

    // 2) 주문/상품/예약/결제 금액과 수량의 기본 규약 검증
    OrderPaymentAssert.requireTotalPrice("order.price", order.getPrice());
    OrderPaymentAssert.requireProductQty("order.quantity", order.getQuantity());
    OrderPaymentAssert.requireProductPrice("productSnapshot.price", productSnapshot.getPrice());
    OrderPaymentAssert.requireProductQty(
        "inventoryReservationSnapshot.reservedQty",
        inventoryReservationSnapshot.getReservedQty());
    OrderPaymentAssert.requirePositiveAmount("before.amount", before.getAmount());

    // 3) 주문과 결제 대상이 동일한지 검증
    ValidationAssert.requireTrue(
        isSamePaymentTarget(order, before),
        "결제 대상이 주문과 일치하지 않습니다.");

    // 4) 주문 상품과 상품 스냅샷이 동일한지 검증
    ValidationAssert.requireTrue(
        Objects.equals(order.getProductId(), productSnapshot.getId()),
        "상품 ID가 주문의 상품 ID와 일치하지 않습니다.");

    // 5) 주문 금액과 상품 스냅샷 금액이 동일한지 검증
    requireAmountEquals(
        order.getPrice(),
        productSnapshot.getPrice(),
        "상품 금액이 주문 금액과 일치하지 않습니다.");

    // 6) 주문 상품과 재고 예약 상품이 동일한지 검증
    ValidationAssert.requireTrue(
        Objects.equals(order.getProductId(), inventoryReservationSnapshot.getProductId()),
        "재고 예약 상품 ID가 주문의 상품 ID와 일치하지 않습니다.");

    // 7) 주문 수량과 재고 예약 수량이 동일한지 검증
    ValidationAssert.requireTrue(
        Objects.equals(order.getQuantity(), inventoryReservationSnapshot.getReservedQty()),
        "재고 예약 수량이 주문 수량과 일치하지 않습니다.");

    // 8) 주문 금액과 결제 대기 금액이 동일한지 검증
    requireAmountEquals(
        order.getPrice(),
        BigDecimal.valueOf(before.getAmount()),
        "결제 금액이 주문 금액과 일치하지 않습니다.");

    // 9) 주문 상태가 결제 확정 가능한 상태인지 검증
    String orderStatus = order.getStatus().getCode();
    ValidationAssert.requireTrue(
        ORDER_STATUS_PREPARE.equals(orderStatus)
            || ORDER_STATUS_PAYMENT_PENDING.equals(orderStatus),
        "주문 상태가 결제 확정 가능한 상태가 아닙니다.");

    // 10) 상품 상태가 판매 가능한 상태인지 검증
    ValidationAssert.requireTrue(
        PRODUCT_STATUS_ACTIVE.equals(productSnapshot.getStatus()),
        "상품 상태가 활성 상태가 아닙니다.");

    // 11) 재고 예약 상태가 보류 상태인지 검증
    ValidationAssert.requireTrue(
        RESERVATION_STATUS_HELD.equals(inventoryReservationSnapshot.getStatus()),
        "재고 예약 상태가 보류 상태가 아닙니다.");

    // 12) 내부 결제 상태가 결제 대기 상태인지 검증
    ValidationAssert.requireTrue(
        PAYMENT_STATUS_PENDING.equals(before.getStatus()),
        "결제 상태가 대기 상태가 아닙니다.");

    // 13) PG 결제 승인 결과가 주문 결제 확정에 사용할 수 있는지 검증
    validateProviderResult(order, providerConfirmResult);

    // 14) 결제 확정 처리에 필요한 계획 객체 생성
    return ConfirmOrderPaymentPlan.builder()
        .orderId(order.getId())
        .idempotencyKey(order.getIdempotencyKey())
        .productId(order.getProductId())
        .price(order.getPrice())
        .productQty(order.getQuantity())
        .orderStatus(orderStatus)
        .reservationStatus(inventoryReservationSnapshot.getStatus())
        .provider(providerConfirmResult.getProvider())
        .providerPaymentKey(providerConfirmResult.getProviderPaymentKey())
        .providerStatus(providerConfirmResult.getProviderStatus())
        .amount(providerConfirmResult.getAmount())
        .currency(providerConfirmResult.getCurrency())
        .method(providerConfirmResult.getMethod())
        .approvedAt(providerConfirmResult.getApprovedAt())
        .rawReceipt(providerConfirmResult.getRawReceipt())
        .build();
  }

  private void validateProviderResult(
      Order order,
      ConfirmProviderResult providerConfirmResult
  ) {
    // 1) PG 결제 승인 결과의 필수 Provider 정보를 검증
    OrderPaymentAssert.requireProvider(
        "providerConfirmResult.provider",
        providerConfirmResult.getProvider());

    // 2) PG 결제 키가 존재하는지 검증
    ValidationAssert.requireNonBlank(
        "providerConfirmResult.providerPaymentKey",
        providerConfirmResult.getProviderPaymentKey());

    // 3) PG 결제 상태가 존재하는지 검증
    ValidationAssert.requireNonBlank(
        "providerConfirmResult.providerStatus",
        providerConfirmResult.getProviderStatus());

    // 4) PG 결제 상태가 시스템에서 처리 가능한 상태인지 검증
    ValidationAssert.requireTrue(
        isKnownProviderStatus(providerConfirmResult.getProviderStatus()),
        "PG 결제 상태는 DONE 또는 FAILED만 허용됩니다.");

    // 5) PG 결제 실패 상태라면 후속 성공 검증을 생략
    if (PROVIDER_STATUS_FAILED.equals(providerConfirmResult.getProviderStatus())) {
      return;
    }

    // 6) PG 결제 승인 금액이 양수인지 검증
    OrderPaymentAssert.requirePositiveAmount(
        "providerConfirmResult.amount",
        providerConfirmResult.getAmount());

    // 7) PG 결제 통화가 유효한지 검증
    OrderPaymentAssert.requireCurrency(
        "providerConfirmResult.currency",
        providerConfirmResult.getCurrency());

    // 8) PG 결제 수단이 존재하는지 검증
    ValidationAssert.requireNonBlank(
        "providerConfirmResult.method",
        providerConfirmResult.getMethod());

    // 9) PG 결제 승인 시간이 존재하는지 검증
    ValidationAssert.requireNonBlank(
        "providerConfirmResult.approvedAt",
        providerConfirmResult.getApprovedAt());

    // 10) PG 결제 상태가 최종 승인 완료 상태인지 검증
    ValidationAssert.requireTrue(
        PROVIDER_STATUS_DONE.equals(providerConfirmResult.getProviderStatus()),
        "PG 결제 상태가 승인 완료 상태가 아닙니다.");

    // 11) PG 결제 승인 금액과 주문 금액이 동일한지 검증
    requireAmountEquals(
        order.getPrice(),
        BigDecimal.valueOf(providerConfirmResult.getAmount()),
        "PG 결제 승인 금액이 주문 금액과 일치하지 않습니다.");
  }

  private boolean isKnownProviderStatus(String providerStatus) {
    // 1) PG 결제 상태가 성공 또는 실패 상태인지 확인
    return PROVIDER_STATUS_DONE.equals(providerStatus)
        || PROVIDER_STATUS_FAILED.equals(providerStatus);
  }

  private boolean isSamePaymentTarget(Order order, PaymentSnapshot before) {
    // 1) 결제 스냅샷이 주문 ID를 직접 대상 ID로 가지는지 확인
    return Objects.equals(order.getId(), before.getTargetId())
        // 2) 결제 ID가 주문 ID와 동일한 레거시 형태인지 확인
        || Objects.equals(order.getId(), before.getId())
        // 3) 결제 ID가 ORDER#{orderId} 형태인지 확인
        || Objects.equals("ORDER#" + order.getId(), before.getId());
  }

  private void requireAmountEquals(
      BigDecimal expected,
      BigDecimal actual,
      String message
  ) {
    // 1) 비교 대상 금액이 유효한 금액인지 검증
    OrderPaymentAssert.requireTotalPrice("expected", expected);
    OrderPaymentAssert.requireTotalPrice("actual", actual);

    // 2) 기대 금액과 실제 금액이 동일한지 검증
    ValidationAssert.requireTrue(expected.compareTo(actual) == 0, message);
  }
}

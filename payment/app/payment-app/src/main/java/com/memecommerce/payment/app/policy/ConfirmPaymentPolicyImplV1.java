package com.memecommerce.payment.app.policy;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.order.port.snapshot.OrderSnapshot;
import com.memecommerce.payment.app.plan.ConfirmPaymentPlan;
import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentStatus;
import com.memecommerce.payment.domain.support.PaymentAssert;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;
import java.math.BigDecimal;
import java.util.Objects;

public class ConfirmPaymentPolicyImplV1 implements ConfirmPaymentPolicy {

  private static final String ORDER_STATUS_PREPARE = "PREPARE";
  private static final String PRODUCT_STATUS_ACTIVE = "ACTIVE";
  private static final String RESERVATION_STATUS_HELD = "HELD";
  private static final String PROVIDER_STATUS_DONE = "DONE";
  private static final String PROVIDER_STATUS_FAILED = "FAILED";

  @Override
  public ConfirmPaymentPlan plan(
      OrderSnapshot orderSnapshot,
      ProductSnapshot productSnapshot,
      InventoryReservationSnapshot inventoryReservationSnapshot,
      Payment before,
      ConfirmProviderResult providerConfirmResult) {

    // 1) 정책 판단 대상 검증
    ValidationAssert.requireNonNull("orderSnapshot", orderSnapshot);
    ValidationAssert.requireNonNull("productSnapshot", productSnapshot);
    ValidationAssert.requireNonNull("inventoryReservationSnapshot", inventoryReservationSnapshot);
    ValidationAssert.requireNonNull("before", before);
    ValidationAssert.requireNonNull("providerConfirmResult", providerConfirmResult);

    // 2) 주문/상품/예약/결제 금액 및 수량 검증
    PaymentAssert.requireTotalPrice("orderSnapshot.price", orderSnapshot.getPrice());
    PaymentAssert.requireProductQty("orderSnapshot.productQty", orderSnapshot.getProductQty());
    PaymentAssert.requireProductPrice("productSnapshot.price", productSnapshot.getPrice());
    PaymentAssert.requireProductQty(
        "inventoryReservationSnapshot.reservedQty",
        inventoryReservationSnapshot.getReservedQty());
    PaymentAssert.requireTotalPrice("before.amount", before.getAmount());
    PaymentAssert.requireProductQty("before.productQty", before.getproductQty());

    // 3) 주문/상품/예약/결제 정합성 검증
    ValidationAssert.requireTrue(
        Objects.equals(orderSnapshot.getId(), before.getId()),
        "결제 ID는 주문 ID와 일치해야 합니다.");
    ValidationAssert.requireTrue(
        Objects.equals(orderSnapshot.getIdempotencyKey(), before.getPaymentIntentId()),
        "결제 의도 ID는 주문 멱등성 키와 일치해야 합니다.");
    requireAmountEquals(
        orderSnapshot.getPrice(),
        before.getAmount(),
        "결제 금액은 주문 금액과 일치해야 합니다.");
    ValidationAssert.requireTrue(
        Objects.equals(orderSnapshot.getProductId(), before.getProductId()),
        "결제 상품 ID는 주문 상품 ID와 일치해야 합니다.");
    ValidationAssert.requireTrue(
        Objects.equals(orderSnapshot.getProductQty(), before.getproductQty()),
        "결제 상품 수량은 주문 상품 수량과 일치해야 합니다.");
    ValidationAssert.requireTrue(
        Objects.equals(orderSnapshot.getProductId(), productSnapshot.getId()),
        "상품 ID는 주문 상품 ID와 일치해야 합니다.");
    requireAmountEquals(
        orderSnapshot.getPrice(),
        productSnapshot.getPrice(),
        "상품 금액은 주문 금액과 일치해야 합니다.");
    ValidationAssert.requireTrue(
        Objects.equals(orderSnapshot.getProductId(), inventoryReservationSnapshot.getProductId()),
        "재고 예약 상품 ID는 주문 상품 ID와 일치해야 합니다.");
    ValidationAssert.requireTrue(
        Objects.equals(orderSnapshot.getProductQty(), inventoryReservationSnapshot.getReservedQty()),
        "재고 예약 수량은 주문 상품 수량과 일치해야 합니다.");

    // 4) 결제 확정 가능 상태 검증
    ValidationAssert.requireTrue(
        ORDER_STATUS_PREPARE.equals(orderSnapshot.getStatus()),
        "주문 상태는 결제 확정 가능한 상태여야 합니다.");
    ValidationAssert.requireTrue(
        PRODUCT_STATUS_ACTIVE.equals(productSnapshot.getStatus()),
        "상품 상태는 판매 가능한 상태여야 합니다.");
    ValidationAssert.requireTrue(
        RESERVATION_STATUS_HELD.equals(inventoryReservationSnapshot.getStatus()),
        "재고 예약 상태는 유지 상태여야 합니다.");
    ValidationAssert.requireTrue(
        before.getStatus() == PaymentStatus.PENDING,
        "결제 상태는 승인 대기 상태여야 합니다.");

    // 5) PG 승인 결과 검증
    validateProviderResult(orderSnapshot, providerConfirmResult);

    // 6) 결제 확정 계획 생성
    return ConfirmPaymentPlan.builder()
        .orderId(orderSnapshot.getId())
        .idempotencyKey(orderSnapshot.getIdempotencyKey())
        .productId(orderSnapshot.getProductId())
        .price(orderSnapshot.getPrice())
        .productQty(orderSnapshot.getProductQty())
        .orderStatus(orderSnapshot.getStatus())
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
      OrderSnapshot orderSnapshot,
      ConfirmProviderResult providerConfirmResult) {

    PaymentAssert.requireProvider("providerConfirmResult.provider", providerConfirmResult.getProvider());
    ValidationAssert.requireNonBlank(
        "providerConfirmResult.providerPaymentKey",
        providerConfirmResult.getProviderPaymentKey());
    ValidationAssert.requireNonBlank(
        "providerConfirmResult.providerStatus",
        providerConfirmResult.getProviderStatus());
    ValidationAssert.requireTrue(
        isKnownProviderStatus(providerConfirmResult.getProviderStatus()),
        "PG 승인 결과 상태는 DONE 또는 FAILED여야 합니다.");

    if (PROVIDER_STATUS_FAILED.equals(providerConfirmResult.getProviderStatus())) {
      return;
    }

    PaymentAssert.requirePositiveAmount(
        "providerConfirmResult.amount",
        providerConfirmResult.getAmount());
    PaymentAssert.requireCurrency(
        "providerConfirmResult.currency",
        providerConfirmResult.getCurrency());
    ValidationAssert.requireNonBlank(
        "providerConfirmResult.method",
        providerConfirmResult.getMethod());
    ValidationAssert.requireNonBlank(
        "providerConfirmResult.approvedAt",
        providerConfirmResult.getApprovedAt());
    ValidationAssert.requireTrue(
        PROVIDER_STATUS_DONE.equals(providerConfirmResult.getProviderStatus()),
        "PG 승인 결과 상태는 DONE이어야 합니다.");
    requireAmountEquals(
        orderSnapshot.getPrice(),
        BigDecimal.valueOf(providerConfirmResult.getAmount()),
        "PG 승인 금액은 주문 금액과 일치해야 합니다.");
  }

  private boolean isKnownProviderStatus(String providerStatus) {
    return PROVIDER_STATUS_DONE.equals(providerStatus)
        || PROVIDER_STATUS_FAILED.equals(providerStatus);
  }

  private void requireAmountEquals(BigDecimal expected, BigDecimal actual, String message) {
    PaymentAssert.requireTotalPrice("expected", expected);
    PaymentAssert.requireTotalPrice("actual", actual);
    ValidationAssert.requireTrue(expected.compareTo(actual) == 0, message);
  }
}
package com.memecommerce.payment.app.policy;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.order.port.usecase.snapshot.OrderSnapshot;
import com.memecommerce.payment.app.plan.ConfirmPaymentPlan;
import com.memecommerce.payment.app.support.ItemTargetSnapshot;
import com.memecommerce.payment.domain.support.PaymentAssert;
import com.memecommerce.payment.port.usecase.request.ConfirmOrderPaymentRequest;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;
import java.math.BigDecimal;
import java.util.Objects;

public class ConfirmPaymentPolicyImplV1 implements ConfirmPaymentPolicy {

  private static final String ORDER_STATUS_PREPARE = "PREPARE";
  private static final String ORDER_STATUS_PAYMENT_PENDING = "PAYMENT_PENDING";
  private static final String RESERVATION_STATUS_HELD = "HELD";
  private static final String PROVIDER_STATUS_DONE = "DONE";
  private static final String PROVIDER_STATUS_FAILED = "FAILED";

  @Override
  public ConfirmPaymentPlan plan(
      ConfirmOrderPaymentRequest request,
      OrderSnapshot orderSnapshot,
      ItemTargetSnapshot itemSnapshot,
      InventoryReservationSnapshot inventoryReservationSnapshot,
      ConfirmProviderResult providerConfirmResult,
      String confirmIdempotencyKey) {

    // 1) 주문/요청자/금액 검증
    ValidationAssert.requireNonBlank("confirmIdempotencyKey", confirmIdempotencyKey);
    ValidationAssert.requireTrue(
        request.getSub().equals(orderSnapshot.getOrderedSub()),
        "주문자만 결제를 확정할 수 있습니다.");
    ValidationAssert.requireTrue(
        orderSnapshot.getPrice().compareTo(BigDecimal.valueOf(request.getAmount())) == 0,
        "결제 요청 금액과 주문 금액이 일치해야 합니다.");

    // 2) 주문 대상과 결제 대상 검증
    ValidationAssert.requireTrue(
        Objects.equals(orderSnapshot.getTargetId(), itemSnapshot.getTargetId()),
        "주문 대상 ID와 결제 대상 ID가 일치해야 합니다.");
    requireAmountEquals(
        orderSnapshot.getPrice(),
        itemSnapshot.getPrice().multiply(BigDecimal.valueOf(orderSnapshot.getProductQty())),
        "주문 금액과 대상 금액이 일치해야 합니다.");

    // 3) Product 주문만 재고 예약 검증
    if (itemSnapshot.requiresInventoryReservation()) {
      ValidationAssert.requireNonNull("inventoryReservationSnapshot", inventoryReservationSnapshot);
      ValidationAssert.requireTrue(
          Objects.equals(orderSnapshot.getProductQty(), inventoryReservationSnapshot.getReservedQty()),
          "재고 예약 수량과 주문 수량이 일치해야 합니다.");
      ValidationAssert.requireTrue(
          RESERVATION_STATUS_HELD.equals(inventoryReservationSnapshot.getStatus()),
          "재고 예약 상태는 HELD여야 합니다.");
    }

    // 4) 결제 확정 가능한 주문 상태 검증
    ValidationAssert.requireTrue(
        ORDER_STATUS_PREPARE.equals(orderSnapshot.getStatus())
            || ORDER_STATUS_PAYMENT_PENDING.equals(orderSnapshot.getStatus()),
        "주문 상태는 결제 확정 가능한 상태여야 합니다.");

    validateProviderResult(orderSnapshot, providerConfirmResult);

    String reservationStatus =
        inventoryReservationSnapshot == null ? null : inventoryReservationSnapshot.getStatus();

    return ConfirmPaymentPlan.builder()
        .orderId(orderSnapshot.getId())
        .idempotencyKey(confirmIdempotencyKey)
        .targetId(orderSnapshot.getTargetId())
        .price(orderSnapshot.getPrice())
        .productQty(orderSnapshot.getProductQty())
        .orderStatus(orderSnapshot.getStatus())
        .reservationStatus(reservationStatus)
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
        "PG 승인 금액과 주문 금액이 일치해야 합니다.");
  }

  @Override
  public void targetPlan(
      String providerStatus, BigDecimal requestAmount, Long providerResultAmount) {
    ValidationAssert.requireTrue(
        PROVIDER_STATUS_DONE.equalsIgnoreCase(providerStatus),
        "PG 결제가 완료되지 않았습니다.");
    ValidationAssert.requireTrue(
        requestAmount.compareTo(BigDecimal.valueOf(providerResultAmount)) == 0,
        "PG 승인 금액과 요청 금액이 일치해야 합니다.");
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

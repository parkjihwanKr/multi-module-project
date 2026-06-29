package com.memecommerce.payment.app.policy;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.payment.app.plan.ConfirmPaymentPlan;
import com.memecommerce.payment.contract.usecase.request.ConfirmOrderPaymentRequest;
import com.memecommerce.payment.domain.support.PaymentAssert;
import com.memecommerce.payment.port.usecase.snapshot.PaymentConfirmTargetSnapshot;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import java.math.BigDecimal;

public class ConfirmPaymentPolicyImplV1 implements ConfirmPaymentPolicy {

  private static final String ORDER_STATUS_PREPARE = "PREPARE";
  private static final String ORDER_STATUS_PAYMENT_PENDING = "PAYMENT_PENDING";
  private static final String PROVIDER_STATUS_DONE = "DONE";
  private static final String PROVIDER_STATUS_FAILED = "FAILED";

  @Override
  public ConfirmPaymentPlan plan(
      ConfirmOrderPaymentRequest request,
      PaymentConfirmTargetSnapshot targetSnapshot,
      ConfirmProviderResult providerConfirmResult,
      String confirmIdempotencyKey) {

    // 1) 요청자와 draft 금액 검증
    ValidationAssert.requireNonBlank("confirmIdempotencyKey", confirmIdempotencyKey);
    ValidationAssert.requireTrue(
        request.getSub().equals(targetSnapshot.getPayerSub()),
        "주문자만 결제를 확정할 수 있습니다.");
    requireAmountEquals(
        targetSnapshot.getAmount(),
        BigDecimal.valueOf(request.getAmount()),
        "결제 요청 금액과 draft 금액이 일치해야 합니다.");

    // 2) 결제 확정 가능한 draft 상태 검증
    ValidationAssert.requireTrue(
        ORDER_STATUS_PREPARE.equals(targetSnapshot.getStatus())
            || ORDER_STATUS_PAYMENT_PENDING.equals(targetSnapshot.getStatus()),
        "결제 확정 가능한 주문 상태가 아닙니다.");

    // 3) PG 승인 결과 검증
    validateProviderResult(targetSnapshot, providerConfirmResult);

    return ConfirmPaymentPlan.builder()
        .orderId(targetSnapshot.getId())
        .idempotencyKey(confirmIdempotencyKey)
        .targetId(targetSnapshot.getItemTargetId())
        .price(targetSnapshot.getAmount())
        .productQty(targetSnapshot.getQuantity())
        .orderStatus(targetSnapshot.getStatus())
        .reservationStatus(null)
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
      PaymentConfirmTargetSnapshot targetSnapshot,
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
        targetSnapshot.getAmount(),
        BigDecimal.valueOf(providerConfirmResult.getAmount()),
        "PG 승인 금액과 draft 금액이 일치해야 합니다.");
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

package com.memecommerce.order.app.policy.confirm;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.order.app.plan.ConfirmOrderPaymentPlan;
import com.memecommerce.order.app.support.ItemTargetSnapshot;
import com.memecommerce.order.app.support.OrderPaymentAssert;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.payment.port.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;
import java.math.BigDecimal;
import java.util.Objects;

public class ConfirmOrderPaymentPolicyImplV1 implements ConfirmOrderPaymentPolicyV1 {

  private static final String ORDER_STATUS_PREPARE = "PREPARE";
  private static final String ORDER_STATUS_PAYMENT_PENDING = "PAYMENT_PENDING";
  private static final String RESERVATION_STATUS_HELD = "HELD";
  private static final String PAYMENT_STATUS_PENDING = "PENDING";
  private static final String PROVIDER_STATUS_DONE = "DONE";
  private static final String PROVIDER_STATUS_FAILED = "FAILED";

  @Override
  public ConfirmOrderPaymentPlan plan(
      Order order,
      ItemTargetSnapshot itemTargetSnapshot,
      InventoryReservationSnapshot inventoryReservationSnapshot,
      PaymentSnapshot before,
      ConfirmProviderResult providerConfirmResult
  ) {
    // 1) 기본 입력 검증
    ValidationAssert.requireNonNull("order", order);
    ValidationAssert.requireNonNull("itemTargetSnapshot", itemTargetSnapshot);
    ValidationAssert.requireNonNull("before", before);
    ValidationAssert.requireNonNull("providerConfirmResult", providerConfirmResult);

    boolean requiresInventoryReservation = itemTargetSnapshot.requiresInventoryReservation();
    if (requiresInventoryReservation) {
      ValidationAssert.requireNonNull(
          "inventoryReservationSnapshot",
          inventoryReservationSnapshot);
    }

    // 2) 주문, 결제, 대상 금액 및 수량 검증
    OrderPaymentAssert.requireTotalPrice("order.price", order.getPrice());
    OrderPaymentAssert.requireProductQty("order.quantity", order.getQuantity());
    OrderPaymentAssert.requireProductPrice("itemTargetSnapshot.price", itemTargetSnapshot.getPrice());
    OrderPaymentAssert.requirePositiveAmount("before.amount", before.getAmount());
    if (requiresInventoryReservation) {
      OrderPaymentAssert.requireProductQty(
          "inventoryReservationSnapshot.reservedQty",
          inventoryReservationSnapshot.getReservedQty());
    }

    // 3) 결제 대상, 주문 대상, 금액 검증
    ValidationAssert.requireTrue(
        isSamePaymentTarget(order, before),
        "결제 대상이 주문과 일치하지 않습니다.");
    ValidationAssert.requireTrue(
        Objects.equals(order.getTargetId(), itemTargetSnapshot.getTargetId()),
        "주문 대상 ID가 상품 스냅샷 ID와 일치하지 않습니다.");
    requireAmountEquals(
        order.getPrice(),
        itemTargetSnapshot.getPrice(),
        "주문 금액과 상품 금액이 일치하지 않습니다.");

    // 4) Product 주문만 재고 예약 검증
    if (requiresInventoryReservation) {
      ValidationAssert.requireTrue(
          Objects.equals(order.getTargetId(), inventoryReservationSnapshot.getProductId()),
          "재고 예약 상품 ID가 주문 대상 ID와 일치하지 않습니다.");
      ValidationAssert.requireTrue(
          Objects.equals(order.getQuantity(), inventoryReservationSnapshot.getReservedQty()),
          "재고 예약 수량이 주문 수량과 일치하지 않습니다.");
      ValidationAssert.requireTrue(
          RESERVATION_STATUS_HELD.equals(inventoryReservationSnapshot.getStatus()),
          "재고 예약 상태가 보류 상태가 아닙니다.");
    }

    // 5) 결제 대기 금액 및 주문/결제 상태 검증
    requireAmountEquals(
        order.getPrice(),
        BigDecimal.valueOf(before.getAmount()),
        "결제 금액이 주문 금액과 일치하지 않습니다.");
    String orderStatus = order.getStatus().getCode();
    ValidationAssert.requireTrue(
        ORDER_STATUS_PREPARE.equals(orderStatus)
            || ORDER_STATUS_PAYMENT_PENDING.equals(orderStatus),
        "주문 상태가 결제 확정 가능한 상태가 아닙니다.");
    ValidationAssert.requireTrue(
        PAYMENT_STATUS_PENDING.equals(before.getStatus()),
        "결제 상태가 대기 상태가 아닙니다.");

    // 6) PG 승인 결과 검증 및 계획 생성
    validateProviderResult(order, providerConfirmResult);
    return ConfirmOrderPaymentPlan.from(
        order, orderStatus, inventoryReservationSnapshot, providerConfirmResult);
  }

  private void validateProviderResult(
      Order order,
      ConfirmProviderResult providerConfirmResult
  ) {
    OrderPaymentAssert.requireProvider(
        "providerConfirmResult.provider",
        providerConfirmResult.getProvider());
    ValidationAssert.requireNonBlank(
        "providerConfirmResult.providerPaymentKey",
        providerConfirmResult.getProviderPaymentKey());
    ValidationAssert.requireNonBlank(
        "providerConfirmResult.providerStatus",
        providerConfirmResult.getProviderStatus());
    ValidationAssert.requireTrue(
        isKnownProviderStatus(providerConfirmResult.getProviderStatus()),
        "PG 결제 상태는 DONE 또는 FAILED만 허용합니다.");

    if (PROVIDER_STATUS_FAILED.equals(providerConfirmResult.getProviderStatus())) {
      return;
    }

    OrderPaymentAssert.requirePositiveAmount(
        "providerConfirmResult.amount",
        providerConfirmResult.getAmount());
    OrderPaymentAssert.requireCurrency(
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
        "PG 결제 상태가 승인 완료 상태가 아닙니다.");
    requireAmountEquals(
        order.getPrice(),
        BigDecimal.valueOf(providerConfirmResult.getAmount()),
        "PG 결제 승인 금액이 주문 금액과 일치하지 않습니다.");
  }

  private boolean isKnownProviderStatus(String providerStatus) {
    return PROVIDER_STATUS_DONE.equals(providerStatus)
        || PROVIDER_STATUS_FAILED.equals(providerStatus);
  }

  private boolean isSamePaymentTarget(Order order, PaymentSnapshot before) {
    return Objects.equals(order.getId(), before.getTargetId())
        || Objects.equals(order.getId(), before.getId())
        || Objects.equals("ORDER#" + order.getId(), before.getId());
  }

  private void requireAmountEquals(
      BigDecimal expected,
      BigDecimal actual,
      String message
  ) {
    OrderPaymentAssert.requireTotalPrice("expected", expected);
    OrderPaymentAssert.requireTotalPrice("actual", actual);
    ValidationAssert.requireTrue(expected.compareTo(actual) == 0, message);
  }
}

package com.memecommerce.payment.app.policy;

import com.memecommerce.order.port.usecase.snapshot.OrderSnapshot;
import com.memecommerce.payment.app.plan.ConfirmPaymentPlan;
import com.memecommerce.payment.app.support.ItemTargetSnapshot;
import com.memecommerce.payment.port.usecase.request.ConfirmOrderPaymentRequest;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;
import java.math.BigDecimal;

public interface ConfirmPaymentPolicy {
  ConfirmPaymentPlan plan(
      ConfirmOrderPaymentRequest request,
      OrderSnapshot orderSnapshot,
      ItemTargetSnapshot itemSnapshot,
      InventoryReservationSnapshot inventoryReservationSnapshot,
      ConfirmProviderResult providerConfirmResult,
      String confirmIdempotencyKey);
  void targetPlan(
      String providerStatus, BigDecimal requestAmount, Long providerResultAmount);
}

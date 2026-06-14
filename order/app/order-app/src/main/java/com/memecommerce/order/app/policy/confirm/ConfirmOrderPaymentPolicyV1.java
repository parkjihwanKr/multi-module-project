package com.memecommerce.order.app.policy.confirm;

import com.memecommerce.order.app.plan.ConfirmOrderPaymentPlan;
import com.memecommerce.order.app.support.ItemTargetSnapshot;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.payment.port.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;

public interface ConfirmOrderPaymentPolicyV1 {
  ConfirmOrderPaymentPlan plan(
      Order order,
      ItemTargetSnapshot itemTargetSnapshot,
      InventoryReservationSnapshot inventoryReservationSnapshot,
      PaymentSnapshot before,
      ConfirmProviderResult providerConfirmResult);
}

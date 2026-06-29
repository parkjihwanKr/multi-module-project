package com.memecommerce.payment.app.policy;

import com.memecommerce.payment.app.plan.ConfirmPaymentPlan;
import com.memecommerce.payment.contract.usecase.request.ConfirmOrderPaymentRequest;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.payment.port.usecase.snapshot.PaymentConfirmTargetSnapshot;
import java.math.BigDecimal;

public interface ConfirmPaymentPolicy {
  ConfirmPaymentPlan plan(
      ConfirmOrderPaymentRequest request,
      PaymentConfirmTargetSnapshot targetSnapshot,
      ConfirmProviderResult providerConfirmResult,
      String confirmIdempotencyKey);
  void targetPlan(
      String providerStatus, BigDecimal requestAmount, Long providerResultAmount);
}

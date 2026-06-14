package com.memecommerce.payment.port.app;

import com.memecommerce.payment.port.usecase.request.ConfirmOrderPaymentRequest;
import com.memecommerce.payment.port.usecase.request.ConfirmTargetPaymentRequest;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;

public interface PaymentCompensateApplicationServiceV1 {
  void compensateConfirmOrder(
      ConfirmOrderPaymentRequest request,
      ConfirmProviderResult providerResult,
      RuntimeException failure);

  void compensateConfirmTarget(
      ConfirmTargetPaymentRequest request,
      ConfirmProviderResult providerResult,
      RuntimeException failure);
}

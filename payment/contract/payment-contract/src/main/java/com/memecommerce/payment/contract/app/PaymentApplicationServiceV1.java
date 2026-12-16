package com.memecommerce.payment.contract.app;

import com.memecommerce.payment.contract.usecase.request.ConfirmTargetPaymentRequest;
import com.memecommerce.payment.contract.usecase.response.ConfirmTargetPaymentResponse;

public interface PaymentApplicationServiceV1 extends ConfirmOrderPaymentApplicationServiceV1 {
  // Legacy code
  ConfirmTargetPaymentResponse confirmTarget(ConfirmTargetPaymentRequest request);
}

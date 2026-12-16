package com.memecommerce.payment.contract.app;

import com.memecommerce.payment.contract.usecase.request.ConfirmTargetPaymentRequest;
import com.memecommerce.payment.contract.usecase.response.ConfirmTargetPaymentResponse;

public interface ConfirmPaymentApplicationServiceV1 extends ConfirmOrderPaymentApplicationServiceV1 {
  ConfirmTargetPaymentResponse confirmTarget(ConfirmTargetPaymentRequest request);
}

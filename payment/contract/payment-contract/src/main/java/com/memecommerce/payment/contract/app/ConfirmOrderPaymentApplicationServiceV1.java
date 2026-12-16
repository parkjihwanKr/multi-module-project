package com.memecommerce.payment.contract.app;

import com.memecommerce.payment.contract.usecase.request.ConfirmOrderPaymentRequest;
import com.memecommerce.payment.contract.usecase.response.ConfirmOrderPaymentResponse;

@FunctionalInterface
public interface ConfirmOrderPaymentApplicationServiceV1 {
  ConfirmOrderPaymentResponse confirmOrder(ConfirmOrderPaymentRequest request);
  default void recoverDueConfirmations() {}
}

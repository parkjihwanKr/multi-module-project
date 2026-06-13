package com.memecommerce.payment.port.app;

import com.memecommerce.payment.port.usecase.request.ConfirmOrderPaymentRequest;
import com.memecommerce.payment.port.usecase.request.ConfirmTargetPaymentRequest;
import com.memecommerce.payment.port.usecase.response.ConfirmOrderPaymentResponse;
import com.memecommerce.payment.port.usecase.response.ConfirmTargetPaymentResponse;

public interface PaymentApplicationServiceV1 {
  ConfirmOrderPaymentResponse confirmOrder(ConfirmOrderPaymentRequest request);
  ConfirmTargetPaymentResponse confirmTarget(ConfirmTargetPaymentRequest request);
}

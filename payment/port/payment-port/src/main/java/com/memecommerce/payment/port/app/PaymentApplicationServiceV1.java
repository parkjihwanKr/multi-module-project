package com.memecommerce.payment.port.app;

import com.memecommerce.payment.port.usecase.request.ConfirmPaymentRequest;
import com.memecommerce.payment.port.usecase.response.ConfirmTossPaymentResponse;

public interface PaymentApplicationServiceV1 {
  ConfirmTossPaymentResponse confirm(ConfirmPaymentRequest request);
}

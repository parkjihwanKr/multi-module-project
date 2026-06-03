package com.memecommerce.order.port.app;

import com.memecommerce.order.port.usecase.request.ConfirmOrderPaymentRequest;
import com.memecommerce.order.port.usecase.response.ConfirmOrderPaymentResponse;

public interface ConfirmOrderPaymentApplicationServiceV1 {
  ConfirmOrderPaymentResponse confirmPayment(ConfirmOrderPaymentRequest request);
}

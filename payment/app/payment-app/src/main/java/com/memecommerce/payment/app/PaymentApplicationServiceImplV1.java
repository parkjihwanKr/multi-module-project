package com.memecommerce.payment.app;

import com.memecommerce.payment.contract.app.ConfirmPaymentApplicationServiceV1;
import com.memecommerce.payment.contract.app.PaymentApplicationServiceV1;
import com.memecommerce.payment.contract.usecase.request.ConfirmOrderPaymentRequest;
import com.memecommerce.payment.contract.usecase.request.ConfirmTargetPaymentRequest;
import com.memecommerce.payment.contract.usecase.response.ConfirmOrderPaymentResponse;
import com.memecommerce.payment.contract.usecase.response.ConfirmTargetPaymentResponse;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentApplicationServiceImplV1 implements PaymentApplicationServiceV1 {
  private final ConfirmPaymentApplicationServiceV1 confirmPaymentApplicationService;

  @Override
  public ConfirmTargetPaymentResponse confirmTarget(ConfirmTargetPaymentRequest request) {
    return confirmPaymentApplicationService.confirmTarget(request);
  }

  @Override
  public ConfirmOrderPaymentResponse confirmOrder(ConfirmOrderPaymentRequest request) {
    return confirmPaymentApplicationService.confirmOrder(request);
  }
}

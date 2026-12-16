package com.memecommerce.payment.port.service;

import com.memecommerce.common.contract.retry.RetryTask;
import com.memecommerce.payment.contract.usecase.request.ConfirmOrderPaymentRequest;
import java.util.List;

public interface PaymentConfirmationRetryServiceV1 {
  RetryTask claim(ConfirmOrderPaymentRequest request);
  void done(RetryTask task);
  void failed(RetryTask task, String errorCode, boolean retryable);
  List<ConfirmOrderPaymentRequest> getDueRequests();
}

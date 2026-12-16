package com.memecommerce.notification.port.email.service;

import com.memecommerce.notification.port.email.usecase.request.ConsumePaymentNotificationRequest;

public interface PaymentNotificationApplicationServiceV1 {
  void consume(ConsumePaymentNotificationRequest request);
}

package com.memecommerce.notification.port.email.service;

import com.memecommerce.notification.port.email.usecase.request.ConsumePaymentNotificationRequest;

public interface PaymentNotificationOutboxServiceV1 {
  void createInApp(ConsumePaymentNotificationRequest request);
  void createEmail(ConsumePaymentNotificationRequest request, String recipient);
}

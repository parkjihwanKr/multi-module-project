package com.memecommerce.notification.port.email.service;

import com.memecommerce.notification.port.email.usecase.request.ConsumeNotificationEmailRequest;

public interface NotificationEmailApplicationServiceV1 {
  void consume(ConsumeNotificationEmailRequest request);
}


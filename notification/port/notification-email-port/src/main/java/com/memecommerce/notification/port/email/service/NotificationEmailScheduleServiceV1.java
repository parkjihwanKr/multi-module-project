package com.memecommerce.notification.port.email.service;

import com.memecommerce.notification.port.email.usecase.command.EmailDeliveryCommand;

public interface NotificationEmailScheduleServiceV1 {
  String schedule(EmailDeliveryCommand plan);
}


package com.memecommerce.notification.port.email.service;

import com.memecommerce.notification.port.email.usecase.request.ConsumeNotificationEmailRequest;
import com.memecommerce.notification.port.email.usecase.command.EmailDeliveryCommand;
import com.memecommerce.notification.port.email.usecase.snapshot.EmailNotificationSnapshot;
import java.util.Optional;

public interface NotificationEmailServiceV1 {
  Optional<EmailDeliveryCommand> getPlan(ConsumeNotificationEmailRequest request);
  EmailNotificationSnapshot getOutbox(ConsumeNotificationEmailRequest request);
  EmailDeliveryCommand prepare(EmailDeliveryCommand plan);
  void complete(EmailDeliveryCommand plan, String scheduleArn);
}

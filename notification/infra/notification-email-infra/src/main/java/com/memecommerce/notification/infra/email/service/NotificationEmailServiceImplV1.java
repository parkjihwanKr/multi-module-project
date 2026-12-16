package com.memecommerce.notification.infra.email.service;

import com.memecommerce.notification.infra.email.repository.NotificationEmailDdbAdapterV1;
import com.memecommerce.notification.port.email.usecase.request.ConsumeNotificationEmailRequest;
import com.memecommerce.notification.port.email.usecase.command.EmailDeliveryCommand;
import com.memecommerce.notification.port.email.usecase.snapshot.EmailNotificationSnapshot;
import com.memecommerce.notification.port.email.service.NotificationEmailServiceV1;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class NotificationEmailServiceImplV1 implements NotificationEmailServiceV1 {

  private final Clock clock;
  private final NotificationEmailDdbAdapterV1 adapter;

  @Override
  public Optional<EmailDeliveryCommand> getPlan(ConsumeNotificationEmailRequest request) {
    return adapter.getPlan(request);
  }

  @Override
  public EmailNotificationSnapshot getOutbox(ConsumeNotificationEmailRequest request){
    return adapter.getOutbox(request);
  }

  @Override
  public EmailDeliveryCommand prepare(EmailDeliveryCommand plan) {
    return adapter.prepare(plan, getNow());
  }

  @Override
  public void complete(EmailDeliveryCommand plan, String scheduleArn) {
    adapter.complete(plan, scheduleArn, getNow());
  }

  private Instant getNow(){
    return Instant.now(clock);
  }
}

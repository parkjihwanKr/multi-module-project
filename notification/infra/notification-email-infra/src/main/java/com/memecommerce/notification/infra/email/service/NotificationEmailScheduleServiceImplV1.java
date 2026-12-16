package com.memecommerce.notification.infra.email.service;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.notification.port.email.usecase.command.EmailDeliveryCommand;
import com.memecommerce.notification.port.email.service.NotificationEmailScheduleServiceV1;
import com.memecommerce.platform.aws.ses.*;

public final class NotificationEmailScheduleServiceImplV1 implements
    NotificationEmailScheduleServiceV1 {
  private final SesEmailScheduler scheduler;
  public NotificationEmailScheduleServiceImplV1(SesEmailScheduler scheduler) {
    this.scheduler = ValidationAssert.requireNonNull("scheduler", scheduler);
  }
  @Override
  public String schedule(EmailDeliveryCommand plan) {
    return scheduler.scheduleIfAbsent(
        ScheduleEmailCommand.of(
            plan.getScheduleName(), plan.getSendAt(),
            SendEmailCommand.text(plan.getFromAddress(), plan.getToAddress(),
            plan.getSubject(), plan.getTextBody())))
        .getScheduleArn();
  }
}


package com.memecommerce.notification.wiring.email;

import com.memecommerce.notification.infra.email.service.PaymentNotificationOutboxServiceImplV1;
import com.memecommerce.user.wiring.export.UserExportWiring;
import com.memecommerce.notification.app.email.PaymentNotificationApplicationServiceImplV1;
import com.memecommerce.notification.port.email.service.PaymentNotificationApplicationServiceV1;
import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.notification.app.email.NotificationEmailApplicationServiceImplV1;
import com.memecommerce.notification.infra.email.repository.NotificationEmailDdbAdapterV1;
import com.memecommerce.notification.infra.email.service.NotificationEmailScheduleServiceImplV1;
import com.memecommerce.notification.infra.email.service.NotificationEmailServiceImplV1;
import com.memecommerce.notification.port.email.service.NotificationEmailApplicationServiceV1;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.aws.scheduler.SchedulerClients;
import com.memecommerce.platform.aws.ses.SesEmailScheduler;
import java.time.Clock;

public final class NotificationEmailWiring {
  private NotificationEmailWiring() {}
  public static NotificationEmailApplicationServiceV1 applicationService() {
    return Holder.APPLICATION_SERVICE;
  }
  public static PaymentNotificationApplicationServiceV1 paymentApplicationService() {
    return PaymentHolder.SERVICE;
  }
  private static final class PaymentHolder {
    private static final PaymentNotificationApplicationServiceV1 SERVICE =
        new PaymentNotificationApplicationServiceImplV1(
            UserExportWiring.useOutboundPort(AwsDdbClients.ddbClient()),
            new PaymentNotificationOutboxServiceImplV1(
                AwsDdbClients.ddbClient(), env("NOTIFICATION_TABLE_OUTBOX_NAME"), Clock.systemUTC()));
  }

  private static String env(String name) {
    return ValidationAssert.requireNonBlank(name, System.getenv(name));
  }
  private static final class Holder {
    private static final Clock CLOCK = Clock.systemUTC();
    private static final NotificationEmailApplicationServiceV1 APPLICATION_SERVICE =
        new NotificationEmailApplicationServiceImplV1(
            CLOCK,
            new NotificationEmailServiceImplV1(
                CLOCK, new NotificationEmailDdbAdapterV1(
                    AwsDdbClients.ddbClient(),
                env("NOTIFICATION_TABLE_OUTBOX_NAME"),
                env("NOTIFICATION_EMAIL_DELIVERY_TABLE_NAME"))),
            new NotificationEmailScheduleServiceImplV1(
                new SesEmailScheduler(
                    SchedulerClients.scheduler(), CLOCK, env("NOTIFICATION_EMAIL_SCHEDULER_ROLE_ARN"),
                    env("NOTIFICATION_EMAIL_SCHEDULE_GROUP"), env("NOTIFICATION_EMAIL_SCHEDULER_DLQ_ARN"))),
            env("NOTIFICATION_EMAIL_FROM_ADDRESS"));
  }
}


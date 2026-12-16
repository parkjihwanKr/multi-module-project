package com.memecommerce.notification.wiring;

import com.memecommerce.notification.app.NotificationApplicationServiceImplV1;
import com.memecommerce.notification.infra.repository.NotificationAtomicRepositoryImplV1;
import com.memecommerce.notification.infra.export.NotificationCommandOutboundPortImplV1;
import com.memecommerce.notification.infra.repository.NotificationQueryRepositoryImplV1;
import com.memecommerce.notification.infra.service.NotificationCommandServiceImplV1;
import com.memecommerce.notification.infra.service.NotificationQueryServiceImplV1;
import com.memecommerce.notification.infra.validator.NotificationValidator;
import com.memecommerce.notification.port.app.NotificationApplicationServiceV1;
import com.memecommerce.notification.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notification.port.repository.NotificationQueryRepositoryV1;
import com.memecommerce.notification.port.service.NotificationCommandServiceV1;
import com.memecommerce.notification.port.service.NotificationQueryServiceV1;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class NotificationWiring {

  private static final String NOTIFICATION_TABLE_NAME =
      Optional.ofNullable(System.getenv("NOTIFICATION_TABLE_NAME"))
          .orElse("memeowhub-notifications");
  private static final LazyWiring<NotificationValidator> cachedValidator =
      new LazyWiring<>(NotificationWiring.class);
  private static final LazyWiring<NotificationApplicationServiceV1> cachedApplicationService =
      new LazyWiring<>(NotificationWiring.class);
  private static final LazyWiring<NotificationQueryRepositoryV1> cachedQueryRepository =
      new LazyWiring<>(NotificationWiring.class);
  private static final LazyWiring<NotificationAtomicRepositoryImplV1> cachedAtomicRepository =
      new LazyWiring<>(NotificationWiring.class);
  private static final LazyWiring<NotificationCommandServiceV1> cachedCommandService =
      new LazyWiring<>(NotificationWiring.class);
  private static final LazyWiring<NotificationCommandOutboundPortV1> cachedCommandOutboundPort =
      new LazyWiring<>(NotificationWiring.class);
  private static final LazyWiring<NotificationQueryServiceV1> cachedQueryService =
      new LazyWiring<>(NotificationWiring.class);

  private NotificationWiring() {}

  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static NotificationApplicationServiceV1 applicationService() {
    return cachedApplicationService.get(
        () ->
            new NotificationApplicationServiceImplV1(
                notificationQueryService(), notificationCommandService()));
  }

  private static NotificationValidator validator() {
    return cachedValidator.get(() -> new NotificationValidator());
  }

  public static NotificationCommandServiceV1 notificationCommandService() {
    return cachedCommandService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new NotificationCommandServiceImplV1(clock(), atomicRepo(dynamoDbClient));
        });
  }

  /**
   * 다른 bounded context가 알림을 생성할 때 사용하는 명령 포트다. NotificationApplicationService를 노출하지 않아 port 계약을
   * 유지한다.
   */
  public static NotificationCommandOutboundPortV1 commandOutboundPort(
      DynamoDbClient dynamoDbClient) {
    return cachedCommandOutboundPort.get(
        () -> new NotificationCommandOutboundPortImplV1(clock(), atomicRepo(dynamoDbClient)));
  }

  public static NotificationQueryServiceV1 notificationQueryService() {
    return cachedQueryService.get(
        () -> new NotificationQueryServiceImplV1(notificationQueryRepository()));
  }

  public static NotificationQueryRepositoryV1 notificationQueryRepository() {
    return cachedQueryRepository.get(
        () ->
            new NotificationQueryRepositoryImplV1(
                AwsDdbClients.ddbClient(), NOTIFICATION_TABLE_NAME, validator()));
  }

  public static NotificationAtomicRepositoryImplV1 atomicRepo(DynamoDbClient dynamoDbClient) {
    return cachedAtomicRepository.get(
        () ->
            new NotificationAtomicRepositoryImplV1(
                dynamoDbClient,
                requireNonBlank("NOTIFICATION_TABLE_NAME", NOTIFICATION_TABLE_NAME),
                validator()));
  }

  private static String requireNonBlank(String name, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalStateException("Missing required env: " + name);
    }
    return value.trim();
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }
}

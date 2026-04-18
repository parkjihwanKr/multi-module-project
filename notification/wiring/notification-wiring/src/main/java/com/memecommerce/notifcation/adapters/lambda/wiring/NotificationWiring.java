package com.memecommerce.notifcation.adapters.lambda.wiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.notifcation.app.NotificationApplicationServiceImplV1;
import com.memecommerce.notifcation.app.NotificationEventApplicationServiceImplV1;
import com.memecommerce.notifcation.infra.export.NotificationCommandOutboundPortImplV1;
import com.memecommerce.notifcation.infra.repository.NotificationAtomicRepositoryImplV1;
import com.memecommerce.notifcation.infra.repository.NotificationQueryRepositoryImplV1;
import com.memecommerce.notifcation.infra.repository.NotificationTransactionRepositoryImplV1;
import com.memecommerce.notifcation.infra.service.NotificationCommandServiceImplV1;
import com.memecommerce.notifcation.infra.service.NotificationOutboxProcessorServiceImplV1;
import com.memecommerce.notifcation.infra.service.NotificationQueryServiceImplV1;
import com.memecommerce.notifcation.infra.validator.NotificationValidator;
import com.memecommerce.notifcation.port.app.NotificationApplicationServiceV1;
import com.memecommerce.notifcation.port.app.NotificationEventApplicationServiceV1;
import com.memecommerce.notifcation.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notifcation.port.repository.NotificationAtomicRepositoryV1;
import com.memecommerce.notifcation.port.repository.NotificationQueryRepositoryV1;
import com.memecommerce.notifcation.port.repository.NotificationTransactionRepositoryV1;
import com.memecommerce.notifcation.port.service.NotificationCommandServiceV1;
import com.memecommerce.notifcation.port.service.NotificationOutboxProcessorServiceV1;
import com.memecommerce.notifcation.port.service.NotificationQueryServiceV1;
import com.memecommerce.platform.adapters.core.json.JsonMapperFactory;
import com.memecommerce.platform.adapters.sqs.SqsEventPublisher;
import com.memecommerce.user.wiring.UserWiring;
import java.time.Clock;
import java.util.Optional;

public final class NotificationWiring {

  private static final String NOTIFICATION_TABLE_NAME =
      Optional.ofNullable(System.getenv("NOTIFICATION_TABLE_NAME"))
          .orElse("memecommerce-notifications");

  private static final String NOTIFICATION_OUTBOX_QUEUE_URL =
      Optional.ofNullable(System.getenv("NOTIFICATION_OUTBOX_QUEUE_URL"))
          .orElse("notification.outbox.fifo");

  private static volatile Clock cachedClock;
  private static volatile ObjectMapper cachedObjectMapper;
  private static volatile SqsEventPublisher cachedSqsEventPublisher;
  private static volatile NotificationValidator cachedValidator;
  private static volatile NotificationOutboxProcessorServiceV1 cachedOutboxProcessorService;
  private static volatile NotificationEventApplicationServiceV1 cachedEventApplicationService;
  private static volatile NotificationCommandOutboundPortV1 cachedNotificationCommandOutboundPort;
  private static volatile NotificationQueryRepositoryV1 cachedQueryRepository;
  private static volatile NotificationAtomicRepositoryV1 cachedAtomicRepository;
  private static volatile NotificationTransactionRepositoryV1 cachedTransactionRepository;
  private static volatile NotificationCommandServiceV1 cachedCommandService;
  private static volatile NotificationQueryServiceV1 cachedQueryService;
  private static volatile NotificationApplicationServiceV1 cachedApplicationService;

  private NotificationWiring() {}

  private static Clock clock() {
    Clock local = cachedClock;
    if (local != null) return local;
    synchronized (NotificationWiring.class) {
      if (cachedClock == null) cachedClock = Clock.systemUTC();

      return cachedClock;
    }
  }

  private static ObjectMapper objectMapper() {
    ObjectMapper local = cachedObjectMapper;
    if (local != null) return local;

    synchronized (NotificationWiring.class) {
      if (cachedObjectMapper == null) {
        cachedObjectMapper = JsonMapperFactory.defaultMapper();
      }
      return cachedObjectMapper;
    }
  }

  private static NotificationValidator validator() {
    NotificationValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (NotificationWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new NotificationValidator();
      }
      return cachedValidator;
    }
  }

  private static SqsEventPublisher sqsEventPublisher() {
    SqsEventPublisher local = cachedSqsEventPublisher;
    if (local != null) return local;

    synchronized (NotificationWiring.class) {
      if (cachedSqsEventPublisher == null) {
        cachedSqsEventPublisher = new SqsEventPublisher(objectMapper());
      }
      return cachedSqsEventPublisher;
    }
  }

  public static NotificationOutboxProcessorServiceV1 notificationOutboxProcessorService() {
    NotificationOutboxProcessorServiceV1 local = cachedOutboxProcessorService;
    if (local != null) return local;

    synchronized (NotificationWiring.class) {
      if (cachedOutboxProcessorService == null) {
        cachedOutboxProcessorService =
            new NotificationOutboxProcessorServiceImplV1(
                notificationQueryRepository(),
                notificationTransactionRepository(),
                sqsEventPublisher(),
                Clock.systemUTC(),
                requireNonBlank("NOTIFICATION_OUTBOX_QUEUE_URL", NOTIFICATION_OUTBOX_QUEUE_URL));
      }
      return cachedOutboxProcessorService;
    }
  }

  public static NotificationEventApplicationServiceV1 notificationEventApplicationService() {
    NotificationEventApplicationServiceV1 local = cachedEventApplicationService;
    if (local != null) return local;

    synchronized (NotificationWiring.class) {
      if (cachedEventApplicationService == null) {
        cachedEventApplicationService =
            new NotificationEventApplicationServiceImplV1(notificationOutboxProcessorService());
      }
      return cachedEventApplicationService;
    }
  }

  public static NotificationApplicationServiceV1 notificationApplicationService() {
    NotificationApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (NotificationWiring.class) {
      if (cachedApplicationService == null) {
        cachedApplicationService =
            new NotificationApplicationServiceImplV1(
                UserWiring.useOutboundPort(),
                notificationQueryService(),
                notificationCommandService(),
                notificationEventApplicationService(),
                commandOutboundPort());
      }
      return cachedApplicationService;
    }
  }

  public static NotificationCommandServiceV1 notificationCommandService() {
    NotificationCommandServiceV1 local = cachedCommandService;
    if (local != null) return local;

    synchronized (NotificationWiring.class) {
      if (cachedCommandService == null) {
        cachedCommandService = new NotificationCommandServiceImplV1(atomicRepo());
      }
      return cachedCommandService;
    }
  }

  public static NotificationQueryServiceV1 notificationQueryService() {
    NotificationQueryServiceV1 local = cachedQueryService;
    if (local != null) return local;

    synchronized (NotificationWiring.class) {
      if (cachedQueryService == null) {
        cachedQueryService = new NotificationQueryServiceImplV1(notificationQueryRepository());
      }
      return cachedQueryService;
    }
  }

  public static NotificationQueryRepositoryV1 notificationQueryRepository() {
    NotificationQueryRepositoryV1 local = cachedQueryRepository;
    if (local != null) return local;

    synchronized (NotificationWiring.class) {
      if (cachedQueryRepository == null) {
        cachedQueryRepository =
            new NotificationQueryRepositoryImplV1(
                AwsClients.ENH, requireNonBlank("NOTIFICATION_TABLE_NAME", NOTIFICATION_TABLE_NAME));
      }
      return cachedQueryRepository;
    }
  }

  public static NotificationAtomicRepositoryV1 atomicRepo() {
    NotificationAtomicRepositoryV1 local = cachedAtomicRepository;
    if (local != null) return local;

    synchronized (NotificationWiring.class) {
      if (cachedAtomicRepository == null) {
        cachedAtomicRepository =
            new NotificationAtomicRepositoryImplV1(
                AwsClients.DDB,
                requireNonBlank("NOTIFICATION_TABLE_NAME", NOTIFICATION_TABLE_NAME),
                validator());
      }
      return cachedAtomicRepository;
    }
  }

  public static NotificationTransactionRepositoryV1 notificationTransactionRepository() {
    NotificationTransactionRepositoryV1 local = cachedTransactionRepository;
    if (local != null) return local;

    synchronized (NotificationWiring.class) {
      if (cachedTransactionRepository == null) {
        cachedTransactionRepository =
            new NotificationTransactionRepositoryImplV1(
                AwsClients.DDB, requireNonBlank("NOTIFICATION_TABLE_NAME", NOTIFICATION_TABLE_NAME));
      }
      return cachedTransactionRepository;
    }
  }

  public static NotificationCommandOutboundPortV1 commandOutboundPort() {
    NotificationCommandOutboundPortV1 local = cachedNotificationCommandOutboundPort;
    if (local != null) return local;

    synchronized (NotificationWiring.class) {
      if (cachedNotificationCommandOutboundPort == null) {
        cachedNotificationCommandOutboundPort =
            new NotificationCommandOutboundPortImplV1(clock(), atomicRepo());
      }
      return cachedNotificationCommandOutboundPort;
    }
  }

  private static String requireNonBlank(String name, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalStateException("Missing required env: " + name);
    }
    return value.trim();
  }
}

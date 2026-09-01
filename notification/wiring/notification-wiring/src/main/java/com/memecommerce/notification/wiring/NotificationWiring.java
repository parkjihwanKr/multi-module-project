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
import java.time.Clock;
import java.util.Optional;

public final class NotificationWiring {

  private static final String NOTIFICATION_TABLE_NAME =
      Optional.ofNullable(System.getenv("NOTIFICATION_TABLE_NAME"))
          .orElse("memeowhub-notifications");
  private static volatile NotificationValidator cachedValidator;
  private static volatile NotificationApplicationServiceV1 cachedApplicationService;
  private static volatile NotificationQueryRepositoryV1 cachedQueryRepository;
  private static volatile NotificationAtomicRepositoryImplV1 cachedAtomicRepository;
  private static volatile NotificationCommandServiceV1 cachedCommandService;
  private static volatile NotificationCommandOutboundPortV1 cachedCommandOutboundPort;
  private static volatile NotificationQueryServiceV1 cachedQueryService;

  private NotificationWiring() {}

  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static NotificationApplicationServiceV1 applicationService() {
    NotificationApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (NotificationWiring.class) {
      if (cachedApplicationService == null) {
        cachedApplicationService = new NotificationApplicationServiceImplV1(
            notificationQueryService(),
            notificationCommandService()
        );
      }
      return cachedApplicationService;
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

  public static NotificationCommandServiceV1 notificationCommandService() {
    NotificationCommandServiceV1 local = cachedCommandService;
    if (local != null) return local;

    synchronized (NotificationWiring.class) {
      if (cachedCommandService == null) {
        cachedCommandService = new NotificationCommandServiceImplV1(clock(), atomicRepo());
      }
      return cachedCommandService;
    }
  }

  /**
   * 다른 bounded context가 알림을 생성할 때 사용하는 명령 포트다.
   * NotificationApplicationService를 노출하지 않아 port 계약을 유지한다.
   */
  public static NotificationCommandOutboundPortV1 commandOutboundPort() {
    NotificationCommandOutboundPortV1 local = cachedCommandOutboundPort;
    if (local != null) return local;

    synchronized (NotificationWiring.class) {
      if (cachedCommandOutboundPort == null) {
        cachedCommandOutboundPort = new NotificationCommandOutboundPortImplV1(clock(), atomicRepo());
      }
      return cachedCommandOutboundPort;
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
                AwsDdbClients.ddbClient(), NOTIFICATION_TABLE_NAME, validator());
      }
      return cachedQueryRepository;
    }
  }

  public static NotificationAtomicRepositoryImplV1 atomicRepo() {
    NotificationAtomicRepositoryImplV1 local = cachedAtomicRepository;
    if (local != null) return local;

    synchronized (NotificationWiring.class) {
      if (cachedAtomicRepository == null) {
        cachedAtomicRepository =
            new NotificationAtomicRepositoryImplV1(
                AwsDdbClients.ddbClient(),
                requireNonBlank("NOTIFICATION_TABLE_NAME", NOTIFICATION_TABLE_NAME),
                validator());
      }
      return cachedAtomicRepository;
    }
  }

  private static String requireNonBlank(String name, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalStateException("Missing required env: " + name);
    }
    return value.trim();
  }
}

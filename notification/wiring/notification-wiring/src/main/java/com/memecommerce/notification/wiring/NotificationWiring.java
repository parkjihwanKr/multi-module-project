package com.memecommerce.notification.wiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.notification.app.NotificationApplicationServiceImplV1;
import com.memecommerce.notification.infra.export.NotificationCommandOutboundPortImplV1;
import com.memecommerce.notification.infra.repository.NotificationAtomicRepositoryImplV1;
import com.memecommerce.notification.infra.repository.NotificationQueryRepositoryImplV1;
import com.memecommerce.notification.infra.repository.NotificationTransactionRepositoryImplV1;
import com.memecommerce.notification.infra.service.NotificationCommandServiceImplV1;
import com.memecommerce.notification.infra.service.NotificationQueryServiceImplV1;
import com.memecommerce.notification.infra.validator.NotificationValidator;
import com.memecommerce.notification.port.app.NotificationApplicationServiceV1;
import com.memecommerce.notification.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notification.port.repository.NotificationQueryRepositoryV1;
import com.memecommerce.notification.port.repository.NotificationTransactionRepositoryV1;
import com.memecommerce.notification.port.service.NotificationCommandServiceV1;
import com.memecommerce.notification.port.service.NotificationQueryServiceV1;
import com.memecommerce.platform.aws.ddb.AwsClients;
import com.memecommerce.user.wiring.export.UserExportWiring;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class NotificationWiring {

  private static final String NOTIFICATION_TABLE_NAME =
      Optional.ofNullable(System.getenv("NOTIFICATION_TABLE_NAME"))
          .orElse("memeowhub-notifications");
  private static volatile ObjectMapper cachedObjectMapper;
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile NotificationValidator cachedValidator;
  private static volatile NotificationApplicationServiceV1 cachedApplicationService;
  private static volatile NotificationCommandOutboundPortV1 cachedNotificationCommandOutboundPort;
  private static volatile NotificationQueryRepositoryV1 cachedQueryRepository;
  private static volatile NotificationAtomicRepositoryImplV1 cachedAtomicRepository;
  private static volatile NotificationTransactionRepositoryV1 cachedTransactionRepository;
  private static volatile NotificationCommandServiceV1 cachedCommandService;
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
            UserExportWiring.useOutboundPort(),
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
                AwsClients.DDB, NOTIFICATION_TABLE_NAME, validator());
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

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (NotificationWiring.class) {
      if (cachedDdbClient == null) {
        cachedDdbClient =
            DynamoDbClient.builder()
                .region(Region.of(Optional.ofNullable(System.getenv("AWS_REGION")).orElse("ap-northeast-2")))
                .httpClient(ddbHttpClient())
                .overrideConfiguration(ddbOverrides())
                .build();
      }
      return cachedDdbClient;
    }
  }

  private static SdkHttpClient ddbHttpClient() {
    SdkHttpClient local = cachedDdbHttpClient;
    if (local != null) {
      return local;
    }

    synchronized (NotificationWiring.class) {
      if (cachedDdbHttpClient == null) {
        cachedDdbHttpClient =
            UrlConnectionHttpClient.builder()
                .connectionTimeout(Duration.ofMillis(250))
                .socketTimeout(Duration.ofMillis(800))
                .build();
      }
      return cachedDdbHttpClient;
    }
  }

  private static ClientOverrideConfiguration ddbOverrides() {
    return ClientOverrideConfiguration.builder()
        .apiCallAttemptTimeout(Duration.ofMillis(800))
        .apiCallTimeout(Duration.ofSeconds(3))
        .retryPolicy(RetryPolicy.builder().numRetries(1).build())
        .build();
  }

  private static String requireNonBlank(String name, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalStateException("Missing required env: " + name);
    }
    return value.trim();
  }
}

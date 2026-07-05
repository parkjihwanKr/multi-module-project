package com.memecommerce.notification.wiring.consumer.event;

import com.memecommerce.notification.infra.consumer.event.repository.NotificationConsumerEventDdbAdapterV1;
import com.memecommerce.notification.infra.consumer.event.service.NotificationConsumerEventServiceImplV1;
import com.memecommerce.notification.infra.consumer.event.validator.NotificationConsumerEventValidator;
import com.memecommerce.notification.port.consumer.event.service.NotificationConsumerEventServiceV1;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.retries.StandardRetryStrategy;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class NotificationConsumerEventWiring {
  private NotificationConsumerEventWiring(){}
  private static final String NOTIFICATION_TABLE_NAME =
      Optional.ofNullable(System.getenv("NOTIFICATION_TABLE_NAME"))
          .orElse("memeowhub-notifications");
  private static final String NOTIFICATION_OUTBOX_TABLE_NAME =
      Optional.ofNullable(System.getenv("NOTIFICATION_TABLE_OUTBOX_NAME"))
          .orElse("memeowhub-notifications-outbox");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static NotificationConsumerEventServiceV1 cachedService;
  private static NotificationConsumerEventDdbAdapterV1 cachedAdapter;
  private static NotificationConsumerEventValidator cachedValidator;
  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static NotificationConsumerEventServiceV1 service(){
    NotificationConsumerEventServiceV1 local = cachedService;
    if (local != null) return local;

    synchronized (NotificationConsumerEventWiring.class) {
      if (cachedService == null) {
        cachedService = new NotificationConsumerEventServiceImplV1(clock(), adapter());
      }
      return cachedService;
    }
  }

  private static NotificationConsumerEventDdbAdapterV1 adapter(){
    NotificationConsumerEventDdbAdapterV1 local = cachedAdapter;
    if (local != null) return local;

    synchronized (NotificationConsumerEventWiring.class) {
      if (cachedAdapter == null) {
        cachedAdapter =
            new NotificationConsumerEventDdbAdapterV1(
                ddbClient(), NOTIFICATION_TABLE_NAME, NOTIFICATION_OUTBOX_TABLE_NAME, validator());
      }
      return cachedAdapter;
    }
  }

  private static NotificationConsumerEventValidator validator(){
    NotificationConsumerEventValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (NotificationConsumerEventWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new NotificationConsumerEventValidator();
      }
      return cachedValidator;
    }
  }

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (NotificationConsumerEventWiring.class) {
      if (cachedDdbClient == null) {
        cachedDdbClient =
            DynamoDbClient.builder()
                .region(Region.of(Optional.ofNullable(System.getenv("AWS_REGION"))
                    .orElse("ap-northeast-2")))
                .httpClient(ddbHttpClient())
                .overrideConfiguration(ddbOverrides())
                .build();
      }
      return cachedDdbClient;
    }
  }

  // 경량 Lambda 사용을 위해 사용, 공식 AWS 문서 참조
  private static SdkHttpClient ddbHttpClient() {
    SdkHttpClient local = cachedDdbHttpClient;
    if (local != null) {
      return local;
    }

    synchronized (NotificationConsumerEventWiring.class) {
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
        .retryStrategy(
            StandardRetryStrategy.builder()
                .maxAttempts(2)
                .build())
        .build();
  }
}

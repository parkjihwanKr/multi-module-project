package com.memecommerce.notification.wiring.consumer.event;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

import com.memecommerce.notification.infra.consumer.event.repository.NotificationConsumerEventDdbAdapterV1;
import com.memecommerce.notification.infra.consumer.event.service.NotificationConsumerEventServiceImplV1;
import com.memecommerce.notification.infra.consumer.event.validator.NotificationConsumerEventValidator;
import com.memecommerce.notification.port.consumer.event.service.NotificationConsumerEventServiceV1;
import com.memecommerce.platform.wiring.LazyWiring;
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
          .orElse("memeowhub-notification-outbox-dev");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final LazyWiring<SdkHttpClient> cachedDdbHttpClient =
      new LazyWiring<>(NotificationConsumerEventWiring.class);
  private static final LazyWiring<NotificationConsumerEventServiceV1> cachedService =
      new LazyWiring<>(NotificationConsumerEventWiring.class);
  private static final LazyWiring<NotificationConsumerEventDdbAdapterV1> cachedAdapter =
      new LazyWiring<>(NotificationConsumerEventWiring.class);
  private static final LazyWiring<NotificationConsumerEventValidator> cachedValidator =
      new LazyWiring<>(NotificationConsumerEventWiring.class);

  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static NotificationConsumerEventServiceV1 service() {
    return cachedService.get(() -> new NotificationConsumerEventServiceImplV1(clock(), adapter()));
  }

  private static NotificationConsumerEventDdbAdapterV1 adapter() {
    return cachedAdapter.get(
        () ->
            new NotificationConsumerEventDdbAdapterV1(
                ddbClient(), NOTIFICATION_TABLE_NAME, NOTIFICATION_OUTBOX_TABLE_NAME, validator()));
  }

  private static NotificationConsumerEventValidator validator() {
    return cachedValidator.get(() -> new NotificationConsumerEventValidator());
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  // 경량 Lambda 사용을 위해 사용, 공식 AWS 문서 참조
  private static SdkHttpClient ddbHttpClient() {
    return cachedDdbHttpClient.get(
        () ->
            UrlConnectionHttpClient.builder()
                .connectionTimeout(Duration.ofMillis(250))
                .socketTimeout(Duration.ofMillis(800))
                .build());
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

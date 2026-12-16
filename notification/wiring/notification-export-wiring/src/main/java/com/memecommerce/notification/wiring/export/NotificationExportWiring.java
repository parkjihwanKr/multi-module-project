package com.memecommerce.notification.wiring.export;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

import com.memecommerce.notification.infra.export.repository.NotificationOutboundDdbAdapterV1;
import com.memecommerce.notification.infra.export.service.NotificationOutboundPortImplV1;
import com.memecommerce.notification.infra.export.validator.NotificationOutboundValidator;
import com.memecommerce.notification.port.export.service.NotificationOutboundPortV1;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class NotificationExportWiring {
  private NotificationExportWiring(){}
  private static final String NOTIFICATION_OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("NOTIFICATION_TABLE_OUTBOX_NAME"))
          .orElse("memeowhub-notification-outbox-dev");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final LazyWiring<SdkHttpClient> cachedDdbHttpClient =
      new LazyWiring<>(NotificationExportWiring.class);
  private static final LazyWiring<NotificationOutboundPortV1> cachedOutboundPort =
      new LazyWiring<>(NotificationExportWiring.class);
  private static final LazyWiring<NotificationOutboundDdbAdapterV1> cachedAdapter =
      new LazyWiring<>(NotificationExportWiring.class);
  private static final LazyWiring<NotificationOutboundValidator> cachedValidator =
      new LazyWiring<>(NotificationExportWiring.class);

  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static NotificationOutboundPortV1 outboundPort() {
    return outboundPort(ddbClient());
  }

  public static NotificationOutboundPortV1 outboundPort(DynamoDbClient dynamoDbClient) {
    return cachedOutboundPort.get(
        () -> new NotificationOutboundPortImplV1(clock(), adapter(dynamoDbClient)));
  }

  private static NotificationOutboundDdbAdapterV1 adapter(DynamoDbClient dynamoDbClient) {
    return cachedAdapter.get(
        () ->
            new NotificationOutboundDdbAdapterV1(
                dynamoDbClient, NOTIFICATION_OUTBOX_TABLE, validator()));
  }

  private static NotificationOutboundValidator validator() {
    return cachedValidator.get(() -> new NotificationOutboundValidator());
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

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
        .retryPolicy(RetryPolicy.builder().numRetries(1).build())
        .build();
  }
}

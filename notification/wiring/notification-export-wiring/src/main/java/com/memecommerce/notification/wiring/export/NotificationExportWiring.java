package com.memecommerce.notification.wiring.export;

import com.memecommerce.notification.infra.export.repository.NotificationOutboundDdbAdapterV1;
import com.memecommerce.notification.infra.export.service.NotificationOutboundPortImplV1;
import com.memecommerce.notification.infra.export.validator.NotificationOutboundValidator;
import com.memecommerce.notification.port.export.service.NotificationOutboundPortV1;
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
          .orElse("memeowhub-notifications-outbox");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile NotificationOutboundPortV1 cachedOutboundPort;
  private static volatile NotificationOutboundDdbAdapterV1 cachedAdapter;
  private static volatile NotificationOutboundValidator cachedValidator;

  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static NotificationOutboundPortV1 outboundPort(DynamoDbClient dynamoDbClient){
    NotificationOutboundPortV1 local = cachedOutboundPort;
    if (local != null) return local;

    synchronized (NotificationExportWiring.class) {
      if (cachedOutboundPort == null) {
        cachedOutboundPort = new NotificationOutboundPortImplV1(
            clock(), adapter(dynamoDbClient)
        );
      }
      return cachedOutboundPort;
    }
  }

  private static NotificationOutboundDdbAdapterV1 adapter(DynamoDbClient dynamoDbClient){
    NotificationOutboundDdbAdapterV1 local = cachedAdapter;
    if (local != null) return local;

    synchronized (NotificationExportWiring.class) {
      if (cachedAdapter == null) {
        cachedAdapter = new NotificationOutboundDdbAdapterV1(
            dynamoDbClient, NOTIFICATION_OUTBOX_TABLE, validator()
        );
      }
      return cachedAdapter;
    }
  }

  private static NotificationOutboundValidator validator(){
    NotificationOutboundValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (NotificationExportWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new NotificationOutboundValidator();
      }
      return cachedValidator;
    }
  }

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (NotificationExportWiring.class) {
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

    synchronized (NotificationExportWiring.class) {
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
}

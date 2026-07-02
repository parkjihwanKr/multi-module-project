package com.memecommerce.order.wiring.event.export;

import com.memecommerce.order.export.event.service.OrderEventOutboundPortV1;
import com.memecommerce.order.infra.event.export.repository.OrderEventOutboundDdbAdapterV1;
import com.memecommerce.order.infra.event.export.service.OrderEventOutboundPortImplV1;
import com.memecommerce.order.infra.event.export.validator.OrderOutboxOutboundValidator;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class OrderEventExportWiring {
  private OrderEventExportWiring(){}
  private static final String OUTBOX_ORDERS_TABLE =
      Optional.ofNullable(System.getenv("OUTBOX_ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_OUTBOX_TABLE_NAME")))
          .orElse("memeowhub-orders-outbox");
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile OrderEventOutboundPortV1 cachedEventOutboundPort;
  private static volatile OrderEventOutboundDdbAdapterV1 cachedAdapter;
  private static volatile OrderOutboxOutboundValidator cachedValidator;
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }
  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (OrderEventExportWiring.class) {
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

    synchronized (OrderEventExportWiring.class) {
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

  public static OrderEventOutboundPortV1 eventOutboundPort() {
    OrderEventOutboundPortV1 local = cachedEventOutboundPort;
    if (local != null) return local;

    synchronized (OrderEventExportWiring.class) {
      if (cachedEventOutboundPort == null) {
        cachedEventOutboundPort = new OrderEventOutboundPortImplV1(clock(), adapter());
      }
      return cachedEventOutboundPort;
    }
  }

  private static OrderEventOutboundDdbAdapterV1 adapter(){
    OrderEventOutboundDdbAdapterV1 local = cachedAdapter;
    if (local != null) return local;

    synchronized (OrderEventExportWiring.class) {
      if (cachedAdapter == null) {
        cachedAdapter = new OrderEventOutboundDdbAdapterV1(ddbClient(), OUTBOX_ORDERS_TABLE, validator());
      }
      return cachedAdapter;
    }
  }

  private static OrderOutboxOutboundValidator validator() {
    OrderOutboxOutboundValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (OrderEventExportWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new OrderOutboxOutboundValidator();
      }
      return cachedValidator;
    }
  }
}

package com.memecommerce.order.wiring.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.emoji.entitlement.wiring.export.EmojiEntitlementExportWiring;
import com.memecommerce.inventory.wiring.outbox.export.InventoryOutboxExportWiring;
import com.memecommerce.memeemoji.entitlement.wiring.export.MemeEmojiEntitlementExportWiring;
import com.memecommerce.order.app.consumer.event.OrderConsumerEventServiceImplV1;
import com.memecommerce.order.infra.consumer.event.repository.OrderConsumerEventDdbAdapterV1;
import com.memecommerce.order.infra.consumer.event.service.OrderConsumerOutboxProcessorServiceImplV1;
import com.memecommerce.order.port.consumer.event.service.OrderConsumerEventServiceV1;
import com.memecommerce.order.port.consumer.event.service.OrderConsumerOutboxProcessorServiceV1;
import com.memecommerce.payment.wiring.event.export.PaymentEventExportWiring;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.reservation.wiring.event.export.InventoryReservationEventExportWiring;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class OrderConsumerEventWiring {
  private OrderConsumerEventWiring() {}

  private static final String ORDERS_TABLE =
      Optional.ofNullable(System.getenv("ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_TABLE_NAME")))
          .orElse("memeowhub-orders");
  private static final String OUTBOX_ORDERS_TABLE =
      Optional.ofNullable(System.getenv("OUTBOX_ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_OUTBOX_TABLE_NAME")))
          .orElse("memeowhub-orders-outbox");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile ObjectMapper cachedObjectMapper;
  private static volatile OrderConsumerEventServiceV1 cachedConsumerEventService;
  private static volatile OrderConsumerOutboxProcessorServiceV1 cachedOutboxProcessorService;
  private static volatile OrderConsumerEventDdbAdapterV1 cachedOrderEventDdbAdapter;

  public static OrderConsumerEventServiceV1 consumerEventService() {
    OrderConsumerEventServiceV1 local = cachedConsumerEventService;
    if (local != null) return local;

    synchronized (OrderConsumerEventWiring.class) {
      if (cachedConsumerEventService != null) return cachedConsumerEventService;
      DynamoDbClient dynamoDbClient = ddbClient();
      cachedConsumerEventService =
          new OrderConsumerEventServiceImplV1(
              outboxProcessorService(dynamoDbClient),
              InventoryOutboxExportWiring.outboundPort(dynamoDbClient),
              InventoryReservationEventExportWiring.eventOutboundPort(dynamoDbClient),
              PaymentEventExportWiring.eventOutboundPort(dynamoDbClient),
              EmojiEntitlementExportWiring.commandOutboundPort(dynamoDbClient),
              MemeEmojiEntitlementExportWiring.outboundPort(dynamoDbClient));
      return cachedConsumerEventService;
    }
  }

  private static OrderConsumerOutboxProcessorServiceV1 outboxProcessorService(DynamoDbClient dynamoDbClient) {
    OrderConsumerOutboxProcessorServiceV1 local = cachedOutboxProcessorService;
    if (local != null) return local;

    synchronized (OrderConsumerEventWiring.class) {
      if (cachedOutboxProcessorService != null) return cachedOutboxProcessorService;
      cachedOutboxProcessorService =
          new OrderConsumerOutboxProcessorServiceImplV1(
              UTC_CLOCK,
              objectMapper(),
              ddbAdapter(dynamoDbClient));
      return cachedOutboxProcessorService;
    }
  }

  private static OrderConsumerEventDdbAdapterV1 ddbAdapter(DynamoDbClient dynamoDbClient) {
    OrderConsumerEventDdbAdapterV1 local = cachedOrderEventDdbAdapter;
    if (local != null) return local;

    synchronized (OrderConsumerEventWiring.class) {
      if (cachedOrderEventDdbAdapter != null) return cachedOrderEventDdbAdapter;

      cachedOrderEventDdbAdapter =
          new OrderConsumerEventDdbAdapterV1(dynamoDbClient, ORDERS_TABLE, OUTBOX_ORDERS_TABLE);
      return cachedOrderEventDdbAdapter;
    }
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  private static SdkHttpClient ddbHttpClient() {
    SdkHttpClient local = cachedDdbHttpClient;
    if (local != null) {
      return local;
    }

    synchronized (OrderConsumerEventWiring.class) {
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

  private static ObjectMapper objectMapper() {
    ObjectMapper local = cachedObjectMapper;
    if (local != null) return local;
    synchronized (OrderConsumerEventWiring.class) {
      if (cachedObjectMapper == null) {
        cachedObjectMapper = JsonMapperFactory.defaultMapper();
      }
      return cachedObjectMapper;
    }
  }
}

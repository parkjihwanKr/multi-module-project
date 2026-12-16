package com.memecommerce.order.wiring.event;

import com.memecommerce.order.wiring.line.OrderLineWiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.emoji.item.entitlement.wiring.consumer.event.EmojiItemEntitlementExportWiring;
import com.memecommerce.inventory.wiring.outbox.export.InventoryOutboxExportWiring;
import com.memecommerce.order.app.consumer.event.OrderConsumerEventServiceImplV1;
import com.memecommerce.order.app.consumer.event.PaymentReconciliationPortAdapter;
import com.memecommerce.order.infra.consumer.event.repository.OrderConsumerEventDdbAdapterV1;
import com.memecommerce.order.infra.consumer.event.service.OrderConsumerOutboxProcessorServiceImplV1;
import com.memecommerce.order.port.consumer.event.service.OrderConsumerEventServiceV1;
import com.memecommerce.order.port.consumer.event.service.OrderConsumerOutboxProcessorServiceV1;
import com.memecommerce.order.wiring.export.OrderExportWiring;
import com.memecommerce.payment.wiring.PaymentWiring;
import com.memecommerce.payment.wiring.event.export.PaymentEventExportWiring;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.reservation.wiring.event.export.InventoryReservationEventExportWiring;
import com.memecommerce.platform.wiring.LazyWiring;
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
  private static final LazyWiring<SdkHttpClient> cachedDdbHttpClient =
      new LazyWiring<>(OrderConsumerEventWiring.class);
  private static final LazyWiring<ObjectMapper> cachedObjectMapper =
      new LazyWiring<>(OrderConsumerEventWiring.class);
  private static final LazyWiring<OrderConsumerEventServiceV1> cachedConsumerEventService =
      new LazyWiring<>(OrderConsumerEventWiring.class);
  private static final LazyWiring<OrderConsumerOutboxProcessorServiceV1>
      cachedOutboxProcessorService = new LazyWiring<>(OrderConsumerEventWiring.class);
  private static final LazyWiring<OrderConsumerEventDdbAdapterV1> cachedOrderEventDdbAdapter =
      new LazyWiring<>(OrderConsumerEventWiring.class);

  public static OrderConsumerEventServiceV1 consumerEventService() {
    return cachedConsumerEventService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new OrderConsumerEventServiceImplV1(
              outboxProcessorService(dynamoDbClient),
              InventoryOutboxExportWiring.outboundPort(dynamoDbClient),
              InventoryReservationEventExportWiring.eventOutboundPort(dynamoDbClient),
              PaymentEventExportWiring.eventOutboundPort(dynamoDbClient),
              EmojiItemEntitlementExportWiring.outboundPort(dynamoDbClient),
              OrderExportWiring.outboundPort(dynamoDbClient),
              new PaymentReconciliationPortAdapter(
                  PaymentWiring.paymentProviderGatewayService(),
                  PaymentWiring.paymentCommandService(dynamoDbClient)));
        });
  }

  private static OrderConsumerOutboxProcessorServiceV1 outboxProcessorService(
      DynamoDbClient dynamoDbClient) {
    return cachedOutboxProcessorService.get(
        () ->
            new OrderConsumerOutboxProcessorServiceImplV1(
                UTC_CLOCK, objectMapper(), ddbAdapter(dynamoDbClient)));
  }

  private static OrderConsumerEventDdbAdapterV1 ddbAdapter(DynamoDbClient dynamoDbClient) {
    return cachedOrderEventDdbAdapter.get(
        () ->
            new OrderConsumerEventDdbAdapterV1(
                dynamoDbClient,
                ORDERS_TABLE,
                OUTBOX_ORDERS_TABLE,
                OrderLineWiring.service(
                    dynamoDbClient,
                    ORDERS_TABLE,
                    OUTBOX_ORDERS_TABLE,
                    System.getenv("RESERVATION_TABLE_NAME"))));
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

  private static ObjectMapper objectMapper() {
    return cachedObjectMapper.get(() -> JsonMapperFactory.defaultMapper());
  }
}

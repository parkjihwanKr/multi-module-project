package com.memecommerce.order.wiring.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.emoji.entitlement.wiring.EmojiEntitlementExportWiring;
import com.memecommerce.inventory.wiring.event.export.InventoryEventExportWiring;
import com.memecommerce.memeemoji.entitlement.wiring.export.MemeEmojiEntitlementExportWiring;
import com.memecommerce.order.app.event.OrderEventApplicationServiceImplV1;
import com.memecommerce.order.contract.app.OrderEventApplicationServiceV1;
import com.memecommerce.order.infra.event.repository.OrderDdbAdapterV1;
import com.memecommerce.order.infra.event.repository.OrderEventDdbAdapterV1;
import com.memecommerce.order.infra.event.service.OrderOutboxProcessorServiceImplV1;
import com.memecommerce.order.infra.event.service.OrderPaymentConfirmedStatusServiceImplV1;
import com.memecommerce.order.port.event.service.OrderOutboxProcessorServiceV1;
import com.memecommerce.order.port.event.service.OrderPaymentConfirmedStatusServiceV1;
import com.memecommerce.payment.wiring.event.export.PaymentEventExportWiring;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.reservation.wiring.event.export.InventoryReservationEventExportWiring;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class OrderEventWiring {
  private OrderEventWiring(){}
  private static final String ORDER_OUTBOX_QUEUE_URL =
      Optional.ofNullable(System.getenv("ORDER_OUTBOX_QUEUE_URL"))
          .orElse("orders.outbox.fifo");
  private static final String ORDERS_TABLE =
      Optional.ofNullable(System.getenv("ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_TABLE_NAME")))
          .orElse("memeowhub-orders");
  private static final String OUTBOX_ORDERS_TABLE =
      Optional.ofNullable(System.getenv("OUTBOX_ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_OUTBOX_TABLE_NAME")))
          .orElse("memeowhub-orders-outbox");
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile SqsEventPublisher cachedSqsPublisher;
  private static volatile ObjectMapper cachedObjectMapper;
  private static volatile OrderEventApplicationServiceV1 cachedEventApplicationService;
  private static volatile OrderPaymentConfirmedStatusServiceV1 cachedOrderPaymentConfirmedStatusService;
  private static volatile OrderOutboxProcessorServiceV1 cachedOutboxInfraService;
  private static volatile OrderEventDdbAdapterV1 cachedOrderEventDdbAdapter;
  private static volatile OrderDdbAdapterV1 cachedOrderDdbAdapter;
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }
  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (OrderEventWiring.class) {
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

    synchronized (OrderEventWiring.class) {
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
    synchronized (OrderEventWiring.class) {
      if (cachedObjectMapper == null) {
        cachedObjectMapper = JsonMapperFactory.defaultMapper();
      }
      return cachedObjectMapper;
    }
  }
  public static OrderEventApplicationServiceV1 orderEventApplicationService() {
    OrderEventApplicationServiceV1 local = cachedEventApplicationService;
    if (local != null) return local;

    synchronized (OrderEventWiring.class) {
      if (cachedEventApplicationService != null) return cachedEventApplicationService;
      cachedEventApplicationService
          = new OrderEventApplicationServiceImplV1(
              orderOutboxProcessorService(),
              InventoryEventExportWiring.eventOutboundPort(),
              InventoryReservationEventExportWiring.eventOutboundPort(),
              PaymentEventExportWiring.eventOutboundPort(),
              EmojiEntitlementExportWiring.commandOutboundPort(),
              MemeEmojiEntitlementExportWiring.commandOutboundPort(),
          orderPaymentConfirmedStatusService());
      return cachedEventApplicationService;
    }
  }

  private static OrderPaymentConfirmedStatusServiceV1 orderPaymentConfirmedStatusService() {
    OrderPaymentConfirmedStatusServiceV1 local = cachedOrderPaymentConfirmedStatusService;
    if (local != null) return local;

    synchronized (OrderEventWiring.class) {
      if (cachedOrderPaymentConfirmedStatusService != null)
        return cachedOrderPaymentConfirmedStatusService;
      cachedOrderPaymentConfirmedStatusService
          = new OrderPaymentConfirmedStatusServiceImplV1(ddbAdapter());

      return cachedOrderPaymentConfirmedStatusService;
    }
  }

  private static OrderOutboxProcessorServiceV1 orderOutboxProcessorService() {
    OrderOutboxProcessorServiceV1 local = cachedOutboxInfraService;
    if (local != null) return local;

    synchronized (OrderEventWiring.class) {
      if (cachedOutboxInfraService != null) return cachedOutboxInfraService;

      String queueUrl = requireNonBlank("ORDER_OUTBOX_QUEUE_URL", ORDER_OUTBOX_QUEUE_URL);

      cachedOutboxInfraService = new OrderOutboxProcessorServiceImplV1(
          clock(), queueUrl, sqsEventPublisher(), objectMapper(), orderEventDdbAdapter());

      return cachedOutboxInfraService;
    }
  }

  private static OrderEventDdbAdapterV1 orderEventDdbAdapter() {
    OrderEventDdbAdapterV1 local = cachedOrderEventDdbAdapter;
    if (local != null) return local;

    synchronized (OrderEventWiring.class) {
      if (cachedOrderEventDdbAdapter != null) return cachedOrderEventDdbAdapter;

      cachedOrderEventDdbAdapter = new OrderEventDdbAdapterV1(ddbClient(), OUTBOX_ORDERS_TABLE);
      return cachedOrderEventDdbAdapter;
    }
  }

  private static OrderDdbAdapterV1 ddbAdapter() {
    OrderDdbAdapterV1 local = cachedOrderDdbAdapter;
    if (local != null) return local;

    synchronized (OrderEventWiring.class) {
      if (cachedOrderDdbAdapter != null) return cachedOrderDdbAdapter;

      cachedOrderDdbAdapter = new OrderDdbAdapterV1(ddbClient(), ORDERS_TABLE);
      return cachedOrderDdbAdapter;
    }
  }

  private static SqsEventPublisher sqsEventPublisher() {
    SqsEventPublisher local = cachedSqsPublisher;
    if (local != null) return local;
    synchronized (OrderEventWiring.class) {
      if (cachedSqsPublisher == null) {
        cachedSqsPublisher = new SqsEventPublisher(objectMapper());
      }
      return cachedSqsPublisher;
    }
  }

  private static String requireNonBlank(String name, String value) {
    if (value == null || value.trim().isEmpty()) {
      throw new IllegalStateException("Missing required env: " + name);
    }
    return value.trim();
  }
}

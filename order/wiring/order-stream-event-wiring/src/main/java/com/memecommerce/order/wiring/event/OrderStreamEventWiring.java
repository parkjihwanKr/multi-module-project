package com.memecommerce.order.wiring.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.order.infra.stream.event.repository.OrderStreamEventDdbAdapterV1;
import com.memecommerce.order.infra.stream.event.service.OrderStreamEventServiceImplV1;
import com.memecommerce.order.port.stream.event.service.OrderStreamEventServiceV1;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.json.JsonMapperFactory;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class OrderStreamEventWiring {
  private OrderStreamEventWiring(){}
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
  private static volatile ObjectMapper cachedObjectMapper;
  private static volatile SqsEventPublisher cachedSqsPublisher;
  private static volatile OrderStreamEventServiceV1 cachedStreamEventService;
  private static volatile OrderStreamEventDdbAdapterV1 cachedOrderEventDdbAdapter;
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }
  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (OrderStreamEventWiring.class) {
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

    synchronized (OrderStreamEventWiring.class) {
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
    synchronized (OrderStreamEventWiring.class) {
      if (cachedObjectMapper == null) {
        cachedObjectMapper = JsonMapperFactory.defaultMapper();
      }
      return cachedObjectMapper;
    }
  }

  public static OrderStreamEventServiceV1 streamEventService() {
    OrderStreamEventServiceV1 local = cachedStreamEventService;
    if (local != null) return local;

    synchronized (OrderStreamEventWiring.class) {
      if (cachedStreamEventService != null) return cachedStreamEventService;
      cachedStreamEventService = new OrderStreamEventServiceImplV1(
          clock(), ORDER_OUTBOX_QUEUE_URL, sqsEventPublisher(), ddbAdapter());
      return cachedStreamEventService;
    }
  }

  private static OrderStreamEventDdbAdapterV1 ddbAdapter() {
    OrderStreamEventDdbAdapterV1 local = cachedOrderEventDdbAdapter;
    if (local != null) return local;

    synchronized (OrderStreamEventWiring.class) {
      if (cachedOrderEventDdbAdapter != null) return cachedOrderEventDdbAdapter;

      cachedOrderEventDdbAdapter = new OrderStreamEventDdbAdapterV1(ddbClient(), OUTBOX_ORDERS_TABLE);
      return cachedOrderEventDdbAdapter;
    }
  }

  private static SqsEventPublisher sqsEventPublisher() {
    SqsEventPublisher local = cachedSqsPublisher;
    if (local != null) return local;
    synchronized (OrderStreamEventWiring.class) {
      if (cachedSqsPublisher == null) {
        cachedSqsPublisher = new SqsEventPublisher(objectMapper());
      }
      return cachedSqsPublisher;
    }
  }
}

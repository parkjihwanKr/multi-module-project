package com.memecommerce.order.wiring.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.order.infra.stream.event.service.OrderStreamEventServiceImplV1;
import com.memecommerce.order.port.stream.event.service.OrderStreamEventServiceV1;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.wiring.LazyWiring;
import java.util.Optional;

public class OrderStreamEventWiring {
  private OrderStreamEventWiring() {}

  private static final String ORDER_OUTBOX_QUEUE_URL =
      Optional.ofNullable(System.getenv("ORDER_OUTBOX_QUEUE_URL")).orElse("orders.outbox.fifo");
  private static final LazyWiring<ObjectMapper> cachedObjectMapper =
      new LazyWiring<>(OrderStreamEventWiring.class);
  private static final LazyWiring<SqsEventPublisher> cachedSqsPublisher =
      new LazyWiring<>(OrderStreamEventWiring.class);
  private static final LazyWiring<OrderStreamEventServiceV1> cachedStreamEventService =
      new LazyWiring<>(OrderStreamEventWiring.class);

  private static ObjectMapper objectMapper() {
    return cachedObjectMapper.get(() -> JsonMapperFactory.defaultMapper());
  }

  public static OrderStreamEventServiceV1 streamEventService() {
    return cachedStreamEventService.get(
        () ->
            new OrderStreamEventServiceImplV1(
                ORDER_OUTBOX_QUEUE_URL,
                sqsEventPublisher(),
                System.getenv("ORDER_EXPIRY_QUEUE_URL"),
                java.time.Clock.systemUTC(),
                new com.memecommerce.order.infra.stream.event.service
                        .OrderStorageScopeServiceImplV1(
                        com.memecommerce.platform.aws.ddb.AwsDdbClients.ddbClient(),
                        System.getenv("ORDERS_TABLE"))
                    ::isBurst,
                System.getenv("BURST_ORDER_OUTBOX_QUEUE_URL"),
                System.getenv("BURST_ORDER_EXPIRY_QUEUE_URL")));
  }

  private static SqsEventPublisher sqsEventPublisher() {
    return cachedSqsPublisher.get(() -> new SqsEventPublisher(objectMapper()));
  }
}

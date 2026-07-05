package com.memecommerce.order.wiring.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.order.infra.stream.event.service.OrderStreamEventServiceImplV1;
import com.memecommerce.order.port.stream.event.service.OrderStreamEventServiceV1;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.json.JsonMapperFactory;
import java.util.Optional;

public class OrderStreamEventWiring {
  private OrderStreamEventWiring(){}
  private static final String ORDER_OUTBOX_QUEUE_URL =
      Optional.ofNullable(System.getenv("ORDER_OUTBOX_QUEUE_URL"))
          .orElse("orders.outbox.fifo");
  private static volatile ObjectMapper cachedObjectMapper;
  private static volatile SqsEventPublisher cachedSqsPublisher;
  private static volatile OrderStreamEventServiceV1 cachedStreamEventService;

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
          ORDER_OUTBOX_QUEUE_URL, sqsEventPublisher());
      return cachedStreamEventService;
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

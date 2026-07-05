package com.memecommerce.notification.wiring.stream.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.notification.port.stream.event.service.NotificationStreamEventServiceV1;
import com.memecommere.notification.infra.stream.event.service.NotificationStreamEventServiceImplV1;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.json.JsonMapperFactory;
import java.util.Optional;

public class NotificationStreamEventWiring {
  private NotificationStreamEventWiring(){}

  private static final String NOTIFICATION_OUTBOX_QUEUE_URL =
      Optional.ofNullable(System.getenv("NOTIFICATION_OUTBOX_QUEUE_URL"))
          .orElse("notification.outbox.fifo");

  private static volatile ObjectMapper cachedObjectMapper;
  private static volatile SqsEventPublisher cachedSqsPublisher;
  private static volatile NotificationStreamEventServiceV1 cachedService;

  public static NotificationStreamEventServiceV1 streamEventService(){
    NotificationStreamEventServiceV1 local = cachedService;
    if (local != null) return local;

    synchronized (NotificationStreamEventWiring.class) {
      if (cachedService == null) {
        cachedService =
            new NotificationStreamEventServiceImplV1(
                sqsEventPublisher(),
                requireNonBlank("NOTIFICATION_OUTBOX_QUEUE_URL", NOTIFICATION_OUTBOX_QUEUE_URL));
      }
      return cachedService;
    }
  }

  public static NotificationStreamEventServiceV1 service(){
    return streamEventService();
  }

  private static SqsEventPublisher sqsEventPublisher() {
    SqsEventPublisher local = cachedSqsPublisher;
    if (local != null) return local;

    synchronized (NotificationStreamEventWiring.class) {
      if (cachedSqsPublisher == null) {
        cachedSqsPublisher = new SqsEventPublisher(objectMapper());
      }
      return cachedSqsPublisher;
    }
  }

  private static ObjectMapper objectMapper() {
    ObjectMapper local = cachedObjectMapper;
    if (local != null) return local;

    synchronized (NotificationStreamEventWiring.class) {
      if (cachedObjectMapper == null) {
        cachedObjectMapper = JsonMapperFactory.defaultMapper();
      }
      return cachedObjectMapper;
    }
  }

  private static String requireNonBlank(String name, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalStateException("Missing required env: " + name);
    }
    return value.trim();
  }
}

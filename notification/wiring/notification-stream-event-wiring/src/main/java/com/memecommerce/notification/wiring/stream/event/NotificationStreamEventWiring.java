package com.memecommerce.notification.wiring.stream.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.notification.port.stream.event.service.NotificationStreamEventServiceV1;
import com.memecommere.notification.infra.stream.event.service.NotificationStreamEventServiceImplV1;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.wiring.LazyWiring;
import java.util.Optional;

public class NotificationStreamEventWiring {
  private NotificationStreamEventWiring(){}

  private static final String NOTIFICATION_OUTBOX_QUEUE_URL =
      Optional.ofNullable(System.getenv("NOTIFICATION_OUTBOX_QUEUE_URL"))
          .orElse("notification.outbox.fifo");

  private static final LazyWiring<ObjectMapper> cachedObjectMapper =
      new LazyWiring<>(NotificationStreamEventWiring.class);
  private static final LazyWiring<SqsEventPublisher> cachedSqsPublisher =
      new LazyWiring<>(NotificationStreamEventWiring.class);
  private static final LazyWiring<NotificationStreamEventServiceV1> cachedService =
      new LazyWiring<>(NotificationStreamEventWiring.class);

  public static NotificationStreamEventServiceV1 streamEventService() {
    return cachedService.get(
        () ->
            new NotificationStreamEventServiceImplV1(
                sqsEventPublisher(),
                requireNonBlank("NOTIFICATION_OUTBOX_QUEUE_URL", NOTIFICATION_OUTBOX_QUEUE_URL)));
  }

  public static NotificationStreamEventServiceV1 service(){
    return streamEventService();
  }

  private static SqsEventPublisher sqsEventPublisher() {
    return cachedSqsPublisher.get(() -> new SqsEventPublisher(objectMapper()));
  }

  private static ObjectMapper objectMapper() {
    return cachedObjectMapper.get(() -> JsonMapperFactory.defaultMapper());
  }

  private static String requireNonBlank(String name, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalStateException("Missing required env: " + name);
    }
    return value.trim();
  }
}

package com.memecommerce.promotion.wiring.stream.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.promotion.infra.stream.event.service.PromotionStreamEventServiceImplV1;
import com.memecommerce.promotion.port.stream.event.service.PromotionStreamEventServiceV1;
import java.util.Optional;

public class PromotionStreamEventWiring {
  private PromotionStreamEventWiring(){}
  private static final String PROMOTION_OUTBOX_QUEUE_URL =
      Optional.ofNullable(System.getenv("PROMOTION_OUTBOX_QUEUE_URL"))
          .orElse("promotions.outbox.fifo");

  private static volatile PromotionStreamEventServiceV1 cachedStreamEventService;
  private static volatile ObjectMapper cachedObjectMapper;
  private static volatile SqsEventPublisher cachedSqsPublisher;

  public static PromotionStreamEventServiceV1 streamEventService() {
    PromotionStreamEventServiceV1 local = cachedStreamEventService;
    if (local != null) return local;

    synchronized (PromotionStreamEventWiring.class) {
      if (cachedStreamEventService == null) {
        cachedStreamEventService =
            new PromotionStreamEventServiceImplV1(
                PROMOTION_OUTBOX_QUEUE_URL,
                sqsEventPublisher());
      }
      return cachedStreamEventService;
    }
  }

  private static SqsEventPublisher sqsEventPublisher() {
    SqsEventPublisher local = cachedSqsPublisher;
    if (local != null) return local;

    synchronized (PromotionStreamEventWiring.class) {
      if (cachedSqsPublisher == null) {
        cachedSqsPublisher = new SqsEventPublisher(objectMapper());
      }
      return cachedSqsPublisher;
    }
  }

  private static ObjectMapper objectMapper() {
    ObjectMapper local = cachedObjectMapper;
    if (local != null) return local;

    synchronized (PromotionStreamEventWiring.class) {
      if (cachedObjectMapper == null) {
        cachedObjectMapper = JsonMapperFactory.defaultMapper();
      }
      return cachedObjectMapper;
    }
  }
}

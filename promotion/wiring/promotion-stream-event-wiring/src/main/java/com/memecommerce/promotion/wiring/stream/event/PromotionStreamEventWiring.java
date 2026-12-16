package com.memecommerce.promotion.wiring.stream.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.promotion.infra.stream.event.service.PromotionStreamEventServiceImplV1;
import com.memecommerce.promotion.port.stream.event.service.PromotionStreamEventServiceV1;
import com.memecommerce.platform.wiring.LazyWiring;
import java.util.Optional;

public class PromotionStreamEventWiring {
  private PromotionStreamEventWiring() {}

  private static final String PROMOTION_OUTBOX_QUEUE_URL =
      Optional.ofNullable(System.getenv("PROMOTION_OUTBOX_QUEUE_URL"))
          .orElse("promotions.outbox.fifo");

  private static final LazyWiring<PromotionStreamEventServiceV1> cachedStreamEventService =
      new LazyWiring<>(PromotionStreamEventWiring.class);
  private static final LazyWiring<ObjectMapper> cachedObjectMapper =
      new LazyWiring<>(PromotionStreamEventWiring.class);
  private static final LazyWiring<SqsEventPublisher> cachedSqsPublisher =
      new LazyWiring<>(PromotionStreamEventWiring.class);

  public static PromotionStreamEventServiceV1 streamEventService() {
    return cachedStreamEventService.get(
        () ->
            new PromotionStreamEventServiceImplV1(PROMOTION_OUTBOX_QUEUE_URL, sqsEventPublisher()));
  }

  private static SqsEventPublisher sqsEventPublisher() {
    return cachedSqsPublisher.get(() -> new SqsEventPublisher(objectMapper()));
  }

  private static ObjectMapper objectMapper() {
    return cachedObjectMapper.get(() -> JsonMapperFactory.defaultMapper());
  }
}

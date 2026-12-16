package com.memecommerce.product.wiring.stream.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.product.infra.stream.event.ProductStreamEventServiceImplV1;
import com.memecommerce.product.port.stream.event.service.ProductStreamEventServiceV1;
import com.memecommerce.platform.wiring.LazyWiring;
import java.util.Optional;

public class ProductStreamEventWiring {
  private ProductStreamEventWiring() {}

  private static final String PRODUCT_STREAM_EVENT_QUEUE_URL =
      Optional.ofNullable(System.getenv("PRODUCT_STREAM_EVENT_QUEUE_URL"))
          .orElse("product.stream.event.fifo");
  private static final LazyWiring<ObjectMapper> cachedObjectMapper =
      new LazyWiring<>(ProductStreamEventWiring.class);
  private static final LazyWiring<ProductStreamEventServiceV1> cachedStreamService =
      new LazyWiring<>(ProductStreamEventWiring.class);

  private static ObjectMapper objectMapper() {
    return cachedObjectMapper.get(() -> JsonMapperFactory.defaultMapper());
  }

  public static ProductStreamEventServiceV1 streamService() {
    return cachedStreamService.get(
        () ->
            new ProductStreamEventServiceImplV1(
                new SqsEventPublisher(objectMapper()), PRODUCT_STREAM_EVENT_QUEUE_URL));
  }
}

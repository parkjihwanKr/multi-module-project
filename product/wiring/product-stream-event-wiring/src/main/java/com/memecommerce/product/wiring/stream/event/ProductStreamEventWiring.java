package com.memecommerce.product.wiring.stream.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.product.infra.stream.event.ProductStreamEventServiceImplV1;
import com.memecommerce.product.port.stream.event.service.ProductStreamEventServiceV1;
import java.util.Optional;

public class ProductStreamEventWiring {
  private ProductStreamEventWiring(){}
  private static final String PRODUCT_STREAM_EVENT_QUEUE_URL =
      Optional.ofNullable(System.getenv("PRODUCT_STREAM_EVENT_QUEUE_URL"))
          .orElse("product.stream.event.fifo");
  private static volatile ObjectMapper cachedObjectMapper;
  private static volatile ProductStreamEventServiceV1 cachedStreamService;

  private static ObjectMapper objectMapper() {
    ObjectMapper local = cachedObjectMapper;
    if (local != null) return local;
    synchronized (ProductStreamEventWiring.class) {
      if (cachedObjectMapper == null) cachedObjectMapper = JsonMapperFactory.defaultMapper();
      return cachedObjectMapper;
    }
  }

  public static ProductStreamEventServiceV1 streamService(){
    ProductStreamEventServiceV1 local = cachedStreamService;
    if (local != null) return local;

    synchronized (ProductStreamEventWiring.class) {
      if (cachedStreamService == null) {
        cachedStreamService = new ProductStreamEventServiceImplV1(
            new SqsEventPublisher(objectMapper()),
            PRODUCT_STREAM_EVENT_QUEUE_URL
        );
      }
      return cachedStreamService;
    }
  }
}

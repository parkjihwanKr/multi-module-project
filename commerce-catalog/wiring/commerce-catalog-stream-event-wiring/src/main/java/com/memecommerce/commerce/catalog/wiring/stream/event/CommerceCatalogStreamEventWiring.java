package com.memecommerce.commerce.catalog.wiring.stream.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.commerce.catalog.infra.stream.event.service.CommerceCatalogStreamEventServiceImplV1;
import com.memecommerce.commerce.catalog.port.stream.event.CommerceCatalogStreamEventServiceV1;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.wiring.LazyWiring;
import java.util.Optional;

public class CommerceCatalogStreamEventWiring {
  private CommerceCatalogStreamEventWiring(){}
  private static final String COMMERCE_CATALOG_CONSUMER_QUEUE_URL =
      Optional.ofNullable(System.getenv("COMMERCE_CATALOG_CONSUMER_QUEUE_URL"))
          .orElseThrow(() -> new IllegalStateException(
              "Missing required env: COMMERCE_CATALOG_CONSUMER_QUEUE_URL"));
  private static final LazyWiring<CommerceCatalogStreamEventServiceV1> cachedService =
      new LazyWiring<>(CommerceCatalogStreamEventWiring.class);
  private static final LazyWiring<ObjectMapper> cachedObjectMapper =
      new LazyWiring<>(CommerceCatalogStreamEventWiring.class);

  public static CommerceCatalogStreamEventServiceV1 service() {
    return cachedService.get(
        () ->
            new CommerceCatalogStreamEventServiceImplV1(
                new SqsEventPublisher(objectMapper()), COMMERCE_CATALOG_CONSUMER_QUEUE_URL));
  }

  private static ObjectMapper objectMapper() {
    return cachedObjectMapper.get(() -> JsonMapperFactory.defaultMapper());
  }
}

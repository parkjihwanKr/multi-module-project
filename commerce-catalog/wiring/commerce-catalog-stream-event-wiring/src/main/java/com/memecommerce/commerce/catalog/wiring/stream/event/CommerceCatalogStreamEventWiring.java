package com.memecommerce.commerce.catalog.wiring.stream.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.commerce.catalog.infra.stream.event.service.CommerceCatalogStreamEventServiceImplV1;
import com.memecommerce.commerce.catalog.port.stream.event.CommerceCatalogStreamEventServiceV1;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.json.JsonMapperFactory;
import java.util.Optional;

public class CommerceCatalogStreamEventWiring {
  private CommerceCatalogStreamEventWiring(){}
  private static final String COMMERCE_CATALOG_CONSUMER_QUEUE_URL =
      Optional.ofNullable(System.getenv("COMMERCE_CATALOG_CONSUMER_QUEUE_URL"))
          .orElseThrow(() -> new IllegalStateException(
              "Missing required env: COMMERCE_CATALOG_CONSUMER_QUEUE_URL"));
  private static volatile CommerceCatalogStreamEventServiceV1 cachedService;
  private static volatile ObjectMapper cachedObjectMapper;

  public static CommerceCatalogStreamEventServiceV1 service(){
    CommerceCatalogStreamEventServiceV1 local = cachedService;
    if (local != null) return local;
    synchronized (CommerceCatalogStreamEventWiring.class) {
      if (cachedService == null) cachedService = new CommerceCatalogStreamEventServiceImplV1(
          new SqsEventPublisher(objectMapper()), COMMERCE_CATALOG_CONSUMER_QUEUE_URL
      );
      return cachedService;
    }
  }

  private static ObjectMapper objectMapper(){
    ObjectMapper local = cachedObjectMapper;
    if (local != null) return local;
    synchronized (CommerceCatalogStreamEventWiring.class) {
      if (cachedObjectMapper == null) cachedObjectMapper = JsonMapperFactory.defaultMapper();
      return cachedObjectMapper;
    }
  }
}

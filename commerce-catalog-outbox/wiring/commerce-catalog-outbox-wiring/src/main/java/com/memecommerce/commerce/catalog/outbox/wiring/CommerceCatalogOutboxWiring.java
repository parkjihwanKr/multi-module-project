package com.memecommerce.commerce.catalog.outbox.wiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.commerce.catalog.outbox.infra.export.CommerceCatalogOutboxOutboundPortImplV1;
import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxOutboundPortV1;
import com.memecommerce.platform.core.json.JsonMapperFactory;
import java.util.Optional;

public class CommerceCatalogOutboxWiring {
  private CommerceCatalogOutboxWiring(){}
  private static final String COMMERCE_CATALOG_OUTBOX_TABLE
      = Optional.ofNullable(System.getenv("COMMERCE_CATALOG_OUTBOX_TABLE "))
      .orElse("memecommerce-catalog-outbox");
  private static volatile ObjectMapper cachedObjectMapper;
  private static volatile CommerceCatalogOutboxOutboundPortV1 cachedCommerceCatalogOutboxOutboundPort;

  public static ObjectMapper objectMapper() {
    ObjectMapper local = cachedObjectMapper;
    if (local != null) return local;
    synchronized (CommerceCatalogOutboxWiring.class) {
      if (cachedObjectMapper == null)
        cachedObjectMapper = JsonMapperFactory.defaultMapper();
      return cachedObjectMapper;
    }
  }
  public static CommerceCatalogOutboxOutboundPortV1 outboundPort() {
    CommerceCatalogOutboxOutboundPortV1 local = cachedCommerceCatalogOutboxOutboundPort;
    if (local != null) return local;

    synchronized (CommerceCatalogOutboxWiring.class) {
      if (cachedCommerceCatalogOutboxOutboundPort == null) {
        cachedCommerceCatalogOutboxOutboundPort =
            new CommerceCatalogOutboxOutboundPortImplV1(objectMapper());
      }
      return cachedCommerceCatalogOutboxOutboundPort;
    }
  }
}

package com.memecommerce.commerce.catalog.outbox.wiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.commerce.catalog.outbox.infra.export.CommerceCatalogOutboxOutboundPortImplV1;
import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxOutboundPortV1;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.wiring.LazyWiring;
import java.util.Optional;

public class CommerceCatalogOutboxWiring {
  private CommerceCatalogOutboxWiring(){}
  private static final String COMMERCE_CATALOG_OUTBOX_TABLE
      = Optional.ofNullable(System.getenv("COMMERCE_CATALOG_OUTBOX_TABLE"))
      .orElse("memeowhub-catalog-outbox");
  private static final LazyWiring<ObjectMapper> cachedObjectMapper =
      new LazyWiring<>(CommerceCatalogOutboxWiring.class);
  private static final LazyWiring<CommerceCatalogOutboxOutboundPortV1>
      cachedCommerceCatalogOutboxOutboundPort = new LazyWiring<>(CommerceCatalogOutboxWiring.class);

  public static ObjectMapper objectMapper() {
    return cachedObjectMapper.get(() -> JsonMapperFactory.defaultMapper());
  }

  public static CommerceCatalogOutboxOutboundPortV1 outboundPort() {
    return cachedCommerceCatalogOutboxOutboundPort.get(
        () -> new CommerceCatalogOutboxOutboundPortImplV1(objectMapper()));
  }
}

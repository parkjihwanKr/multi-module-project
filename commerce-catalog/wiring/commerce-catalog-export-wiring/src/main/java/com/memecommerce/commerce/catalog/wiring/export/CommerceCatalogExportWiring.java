package com.memecommerce.commerce.catalog.wiring.export;

import com.memecommerce.commerce.catalog.infra.export.repository.CommerceCatalogDdbOutboundAdapterV1;
import com.memecommerce.commerce.catalog.infra.export.service.CommerceCatalogQueryOutboundPortImplV1;
import com.memecommerce.commerce.catalog.infra.export.validator.CommerceCatalogOutboundValidator;
import com.memecommerce.commerce.catalog.port.export.service.CommerceCatalogQueryOutboundPortV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class CommerceCatalogExportWiring {
  private CommerceCatalogExportWiring(){}

  private static final String COMMERCE_CATALOG_TABLE
      = Optional.ofNullable(System.getenv("COMMERCE_CATALOG_TABLE"))
      .orElse("memeowhub-commerce-catalog-dev");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile CommerceCatalogQueryOutboundPortV1 cachedQueryOutboundPort;
  private static volatile CommerceCatalogDdbOutboundAdapterV1 cachedRepository;
  private static volatile CommerceCatalogOutboundValidator cachedValidator;
  private static Clock clock() {
    return UTC_CLOCK;
  }
  public static CommerceCatalogQueryOutboundPortV1 outboundPort(DynamoDbClient dynamoDbClient){
    CommerceCatalogQueryOutboundPortV1 local = cachedQueryOutboundPort;
    if (local != null) {
      return local;
    }
    synchronized (CommerceCatalogExportWiring.class) {
      if (cachedQueryOutboundPort == null) {
        cachedQueryOutboundPort = new CommerceCatalogQueryOutboundPortImplV1(adapter(dynamoDbClient));
      }
      return cachedQueryOutboundPort;
    }
  }
  
  private static CommerceCatalogDdbOutboundAdapterV1 adapter(DynamoDbClient dynamoDbClient) {
    CommerceCatalogDdbOutboundAdapterV1 local = cachedRepository;
    if (local != null) return local;

    synchronized (CommerceCatalogExportWiring.class) {
      if (cachedRepository != null) return cachedRepository;
      cachedRepository = new CommerceCatalogDdbOutboundAdapterV1(dynamoDbClient, COMMERCE_CATALOG_TABLE, validator());
      return cachedRepository;
    }
  }

  private static CommerceCatalogOutboundValidator validator() {
    CommerceCatalogOutboundValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (CommerceCatalogExportWiring.class) {
      if (cachedValidator != null) return cachedValidator;
      cachedValidator = new CommerceCatalogOutboundValidator();
      return cachedValidator;
    }
  }

}

package com.memecommerce.commerce.catalog.wiring.outbox.export;

import com.memecommerce.commerce.catalog.infra.ddb.repository.CommerceCatalogOutboxCommandDdbAdapterV1;
import com.memecommerce.commerce.catalog.infra.ddb.service.CommerceCatalogOutboxCommandOutboundPortImplV1;
import com.memecommerce.commerce.catalog.infra.ddb.validator.CommerceCatalogOutboxOutboundValidator;
import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxCommandOutboundPortV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class CommerceCatalogOutboxExportWiring {
  private CommerceCatalogOutboxExportWiring(){}
  private static final String COMMERCE_CATALOG_OUTBOX_TABLE
      = Optional.ofNullable(System.getenv("COMMERCE_CATALOG_OUTBOX_TABLE"))
      .orElse("memeowhub-catalog-outbox");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile CommerceCatalogOutboxCommandOutboundPortV1 cachedOutboundPort;
  private static volatile CommerceCatalogOutboxCommandDdbAdapterV1 cachedAdapter;
  private static volatile CommerceCatalogOutboxOutboundValidator cachedValidator;
  private static Clock clock() {
    return UTC_CLOCK;
  }
  public static CommerceCatalogOutboxCommandOutboundPortV1 outboundPort(DynamoDbClient dynamoDbClient){
    CommerceCatalogOutboxCommandOutboundPortV1 local = cachedOutboundPort;
    if (local != null) return local;

    synchronized (CommerceCatalogOutboxExportWiring.class) {
      if (cachedOutboundPort == null) {
        cachedOutboundPort = new CommerceCatalogOutboxCommandOutboundPortImplV1(
            clock(), adapter(dynamoDbClient)
        );
      }
      return cachedOutboundPort;
    }
  }

  private static CommerceCatalogOutboxCommandDdbAdapterV1 adapter(DynamoDbClient dynamoDbClient){
    CommerceCatalogOutboxCommandDdbAdapterV1 local = cachedAdapter;
    if (local != null) return local;

    synchronized (CommerceCatalogOutboxExportWiring.class) {
      if (cachedAdapter == null) {
        cachedAdapter = new CommerceCatalogOutboxCommandDdbAdapterV1(
            dynamoDbClient, COMMERCE_CATALOG_OUTBOX_TABLE, validator()
        );
      }
      return cachedAdapter;
    }
  }

  private static CommerceCatalogOutboxOutboundValidator validator(){
    CommerceCatalogOutboxOutboundValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (CommerceCatalogOutboxExportWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new CommerceCatalogOutboxOutboundValidator();
      }
      return cachedValidator;
    }
  }
}

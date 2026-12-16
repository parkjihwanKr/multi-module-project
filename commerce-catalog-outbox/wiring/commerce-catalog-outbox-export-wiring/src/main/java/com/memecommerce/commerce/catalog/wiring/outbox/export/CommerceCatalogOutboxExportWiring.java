package com.memecommerce.commerce.catalog.wiring.outbox.export;

import com.memecommerce.commerce.catalog.infra.ddb.repository.CommerceCatalogOutboxCommandDdbAdapterV1;
import com.memecommerce.commerce.catalog.infra.ddb.service.CommerceCatalogOutboxCommandOutboundPortImplV1;
import com.memecommerce.commerce.catalog.infra.ddb.validator.CommerceCatalogOutboxOutboundValidator;
import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxCommandOutboundPortV1;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class CommerceCatalogOutboxExportWiring {
  private CommerceCatalogOutboxExportWiring(){}
  private static final String COMMERCE_CATALOG_OUTBOX_TABLE
      = Optional.ofNullable(System.getenv("COMMERCE_CATALOG_OUTBOX_TABLE"))
      .orElse("memeowhub-catalog-outbox");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final LazyWiring<CommerceCatalogOutboxCommandOutboundPortV1> cachedOutboundPort =
      new LazyWiring<>(CommerceCatalogOutboxExportWiring.class);
  private static final LazyWiring<CommerceCatalogOutboxCommandDdbAdapterV1> cachedAdapter =
      new LazyWiring<>(CommerceCatalogOutboxExportWiring.class);
  private static final LazyWiring<CommerceCatalogOutboxOutboundValidator> cachedValidator =
      new LazyWiring<>(CommerceCatalogOutboxExportWiring.class);

  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static CommerceCatalogOutboxCommandOutboundPortV1 outboundPort(
      DynamoDbClient dynamoDbClient) {
    return cachedOutboundPort.get(
        () -> new CommerceCatalogOutboxCommandOutboundPortImplV1(clock(), adapter(dynamoDbClient)));
  }

  private static CommerceCatalogOutboxCommandDdbAdapterV1 adapter(DynamoDbClient dynamoDbClient) {
    return cachedAdapter.get(
        () ->
            new CommerceCatalogOutboxCommandDdbAdapterV1(
                dynamoDbClient, COMMERCE_CATALOG_OUTBOX_TABLE, validator()));
  }

  private static CommerceCatalogOutboxOutboundValidator validator() {
    return cachedValidator.get(() -> new CommerceCatalogOutboxOutboundValidator());
  }
}

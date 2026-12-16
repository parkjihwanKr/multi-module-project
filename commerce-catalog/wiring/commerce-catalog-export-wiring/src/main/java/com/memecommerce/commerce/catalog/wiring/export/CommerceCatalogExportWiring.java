package com.memecommerce.commerce.catalog.wiring.export;

import com.memecommerce.commerce.catalog.infra.export.repository.CommerceCatalogDdbOutboundAdapterV1;
import com.memecommerce.commerce.catalog.infra.export.service.CommerceCatalogQueryOutboundPortImplV1;
import com.memecommerce.commerce.catalog.infra.export.validator.CommerceCatalogOutboundValidator;
import com.memecommerce.commerce.catalog.port.export.service.CommerceCatalogQueryOutboundPortV1;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class CommerceCatalogExportWiring {
  private CommerceCatalogExportWiring(){}

  private static final String COMMERCE_CATALOG_TABLE
      = Optional.ofNullable(System.getenv("COMMERCE_CATALOG_TABLE"))
      .orElse("memeowhub-commerce-catalog-dev");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final LazyWiring<CommerceCatalogQueryOutboundPortV1> cachedQueryOutboundPort =
      new LazyWiring<>(CommerceCatalogExportWiring.class);
  private static final LazyWiring<CommerceCatalogDdbOutboundAdapterV1> cachedRepository =
      new LazyWiring<>(CommerceCatalogExportWiring.class);
  private static final LazyWiring<CommerceCatalogOutboundValidator> cachedValidator =
      new LazyWiring<>(CommerceCatalogExportWiring.class);

  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static CommerceCatalogQueryOutboundPortV1 outboundPort(DynamoDbClient dynamoDbClient) {
    return cachedQueryOutboundPort.get(
        () -> new CommerceCatalogQueryOutboundPortImplV1(adapter(dynamoDbClient)));
  }

  private static CommerceCatalogDdbOutboundAdapterV1 adapter(DynamoDbClient dynamoDbClient) {
    return cachedRepository.get(
        () ->
            new CommerceCatalogDdbOutboundAdapterV1(
                dynamoDbClient, COMMERCE_CATALOG_TABLE, validator()));
  }

  private static CommerceCatalogOutboundValidator validator() {
    return cachedValidator.get(() -> new CommerceCatalogOutboundValidator());
  }
}

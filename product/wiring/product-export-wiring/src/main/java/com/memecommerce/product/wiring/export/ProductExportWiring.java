package com.memecommerce.product.wiring.export;

import com.memecommerce.product.infra.export.repository.ProductSnapshotDdbOutboundAdapterImplV1;
import com.memecommerce.product.infra.export.service.ProductCommandOutboundPortImplV1;
import com.memecommerce.product.infra.export.service.ProductQueryOutboundPortImplV1;
import com.memecommerce.product.infra.export.validator.ProductOutboundValidator;
import com.memecommerce.product.port.export.service.ProductCommandOutboundPortV1;
import com.memecommerce.product.port.export.service.ProductQueryOutboundPortV1;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class ProductExportWiring {
  private ProductExportWiring() {}

  private static final LazyWiring<ProductQueryOutboundPortV1> cachedQueryOutboundPort =
      new LazyWiring<>(ProductExportWiring.class);
  private static final LazyWiring<ProductCommandOutboundPortV1> cachedCommandOutboundPort =
      new LazyWiring<>(ProductExportWiring.class);
  private static final LazyWiring<ProductSnapshotDdbOutboundAdapterImplV1> cachedAdapter =
      new LazyWiring<>(ProductExportWiring.class);
  private static final LazyWiring<ProductOutboundValidator> cachedOutboundValidator =
      new LazyWiring<>(ProductExportWiring.class);

  private static final String PRODUCT_TABLE =
      Optional.ofNullable(System.getenv("PRODUCTS_TABLE")).orElse("memeowhub-products");
  private static final String INVENTORY_TABLE =
      Optional.ofNullable(System.getenv("INVENTORY_TABLE")).orElse("memeowhub-inventory-dev");
  private static final String COMMERCE_CATALOG_OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("COMMERCE_CATALOG_OUTBOX_TABLE"))
          .orElse("memeowhub-commerce-catalog-outbox");
  private static final Clock UTC_CLOCK = Clock.systemUTC();

  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static ProductQueryOutboundPortV1 queryOutboundPort(DynamoDbClient dynamoDbClient) {
    return cachedQueryOutboundPort.get(
        () -> new ProductQueryOutboundPortImplV1(outboundAdapter(dynamoDbClient)));
  }

  private static ProductSnapshotDdbOutboundAdapterImplV1 outboundAdapter(
      DynamoDbClient dynamoDbClient) {
    return cachedAdapter.get(
        () ->
            new ProductSnapshotDdbOutboundAdapterImplV1(
                dynamoDbClient,
                PRODUCT_TABLE,
                INVENTORY_TABLE,
                COMMERCE_CATALOG_OUTBOX_TABLE,
                outboundValidator()));
  }

  public static ProductOutboundValidator outboundValidator() {
    return cachedOutboundValidator.get(() -> new ProductOutboundValidator());
  }

  public static ProductCommandOutboundPortV1 commandOutboundPort(DynamoDbClient dynamoDbClient) {
    return cachedCommandOutboundPort.get(
        () -> new ProductCommandOutboundPortImplV1(outboundAdapter(dynamoDbClient), clock()));
  }
}

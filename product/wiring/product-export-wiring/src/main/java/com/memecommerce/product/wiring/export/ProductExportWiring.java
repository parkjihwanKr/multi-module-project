package com.memecommerce.product.wiring.export;

import com.memecommerce.product.infra.export.repository.ProductSnapshotDdbOutboundAdapterImplV1;
import com.memecommerce.product.infra.export.service.ProductCommandOutboundPortImplV1;
import com.memecommerce.product.infra.export.service.ProductQueryOutboundPortImplV1;
import com.memecommerce.product.infra.export.validator.ProductOutboundValidator;
import com.memecommerce.product.port.export.service.ProductCommandOutboundPortV1;
import com.memecommerce.product.port.export.service.ProductQueryOutboundPortV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class ProductExportWiring {
  private ProductExportWiring(){}
  private static volatile ProductQueryOutboundPortV1 cachedQueryOutboundPort;
  private static volatile ProductCommandOutboundPortV1 cachedCommandOutboundPort;
  private static volatile ProductSnapshotDdbOutboundAdapterImplV1 cachedAdapter;
  private static volatile ProductOutboundValidator cachedOutboundValidator;

  private static final String PRODUCT_TABLE = Optional.ofNullable(System.getenv("PRODUCTS_TABLE"))
      .orElse("memeowhub-products");
  private static final String PRODUCT_OUTBOX_TABLE = Optional.ofNullable(System.getenv("PRODUCTS_OUTBOX_TABLE"))
      .orElse("memeowhub-products-outbox");
  private static final String INVENTORY_TABLE = Optional.ofNullable(System.getenv("INVENTORY_TABLE"))
      .orElse("memeowhub-inventory");
  private static final String COMMERCE_CATALOG_OUTBOX_TABLE = Optional.ofNullable(
      System.getenv("COMMERCE_CATALOG_OUTBOX_TABLE")).orElse("memeowhub-commerce-catalog-outbox");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static ProductQueryOutboundPortV1 queryOutboundPort(DynamoDbClient dynamoDbClient) {
    ProductQueryOutboundPortV1 local = cachedQueryOutboundPort;
    if (local != null) return local;

    synchronized (ProductExportWiring.class) {
      if (cachedQueryOutboundPort != null) return cachedQueryOutboundPort;
      cachedQueryOutboundPort
          = new ProductQueryOutboundPortImplV1(outboundAdapter(dynamoDbClient));
      return cachedQueryOutboundPort;
    }
  }

  private static ProductSnapshotDdbOutboundAdapterImplV1 outboundAdapter(DynamoDbClient dynamoDbClient) {
    ProductSnapshotDdbOutboundAdapterImplV1 local = cachedAdapter;
    if (local != null) return local;

    synchronized (ProductExportWiring.class) {
      if (cachedAdapter != null) return cachedAdapter;
      cachedAdapter = new ProductSnapshotDdbOutboundAdapterImplV1(
          dynamoDbClient,
          PRODUCT_TABLE,
          PRODUCT_OUTBOX_TABLE,
          INVENTORY_TABLE,
          COMMERCE_CATALOG_OUTBOX_TABLE,
          outboundValidator());
      return cachedAdapter;
    }
  }

  public static ProductOutboundValidator outboundValidator() {
    ProductOutboundValidator local = cachedOutboundValidator;
    if (local != null) return local;

    synchronized (ProductExportWiring.class) {
      if (cachedOutboundValidator != null) return cachedOutboundValidator;
      cachedOutboundValidator = new ProductOutboundValidator();
      return cachedOutboundValidator;
    }
  }

  public static ProductCommandOutboundPortV1 commandOutboundPort(DynamoDbClient dynamoDbClient){
    ProductCommandOutboundPortV1 local = cachedCommandOutboundPort;
    if (local != null) return local;

    synchronized (ProductExportWiring.class) {
      if (cachedCommandOutboundPort != null) return cachedCommandOutboundPort;
      cachedCommandOutboundPort = new ProductCommandOutboundPortImplV1(
          outboundAdapter(dynamoDbClient), clock());
      return cachedCommandOutboundPort;
    }
  }
}

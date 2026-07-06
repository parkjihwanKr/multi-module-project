package com.memecommerce.product.wiring.export;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

import com.memecommerce.product.infra.export.repository.ProductSnapshotDdbOutboundAdapterImplV1;
import com.memecommerce.product.infra.export.service.ProductQueryOutboundPortImplV1;
import com.memecommerce.product.infra.export.validator.ProductOutboundValidator;
import com.memecommerce.product.port.export.service.ProductQueryOutboundPortV1;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class ProductExportWiring {
  private ProductExportWiring(){}
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile ProductQueryOutboundPortV1 cachedQueryOutboundPort;
  private static volatile ProductSnapshotDdbOutboundAdapterImplV1 cachedAdapter;
  private static volatile ProductOutboundValidator cachedOutboundValidator;

  private static final String PRODUCT_TABLE = Optional.ofNullable(System.getenv("PRODUCTS_TABLE"))
      .orElse("memeowhub-products");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }
  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  private static SdkHttpClient ddbHttpClient() {
    SdkHttpClient local = cachedDdbHttpClient;
    if (local != null) {
      return local;
    }

    synchronized (ProductExportWiring.class) {
      if (cachedDdbHttpClient == null) {
        cachedDdbHttpClient =
            UrlConnectionHttpClient.builder()
                .connectionTimeout(Duration.ofMillis(250))
                .socketTimeout(Duration.ofMillis(800))
                .build();
      }
      return cachedDdbHttpClient;
    }
  }

  private static ClientOverrideConfiguration ddbOverrides() {
    return ClientOverrideConfiguration.builder()
        .apiCallAttemptTimeout(Duration.ofMillis(800))
        .apiCallTimeout(Duration.ofSeconds(3))
        .retryPolicy(RetryPolicy.builder().numRetries(1).build())
        .build();
  }

  public static ProductQueryOutboundPortV1 queryOutboundPort() {
    ProductQueryOutboundPortV1 local = cachedQueryOutboundPort;
    if (local != null) return local;

    synchronized (ProductExportWiring.class) {
      if (cachedQueryOutboundPort != null) return cachedQueryOutboundPort;
      cachedQueryOutboundPort = new ProductQueryOutboundPortImplV1(outboundAdapter());
      return cachedQueryOutboundPort;
    }
  }

  public static ProductQueryOutboundPortV1 queryOutboundPort(DynamoDbClient dynamoDbClient) {
    return new ProductQueryOutboundPortImplV1(
        new ProductSnapshotDdbOutboundAdapterImplV1(dynamoDbClient, PRODUCT_TABLE, outboundValidator()));
  }

  public static ProductSnapshotDdbOutboundAdapterImplV1 outboundAdapter() {
    ProductSnapshotDdbOutboundAdapterImplV1 local = cachedAdapter;
    if (local != null) return local;

    synchronized (ProductExportWiring.class) {
      if (cachedAdapter != null) return cachedAdapter;
      cachedAdapter
          = new ProductSnapshotDdbOutboundAdapterImplV1(ddbClient(), PRODUCT_TABLE, outboundValidator());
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
}

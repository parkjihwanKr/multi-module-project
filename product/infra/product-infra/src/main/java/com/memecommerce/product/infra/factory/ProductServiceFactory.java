package com.memecommerce.product.infra.factory;

import com.memecommerce.product.domain.factory.ProductFactory;
import com.memecommerce.product.domain.repository.ProductRepositoryV1;
import com.memecommerce.product.domain.service.ProductServiceImplV1;
import com.memecommerce.product.domain.service.ProductServiceV1;
import com.memecommerce.product.infra.repository.ProductRepositoryImplV1;
import java.net.URI;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class ProductServiceFactory {
  private static final String ENV_TABLE
      = Optional.ofNullable(System.getenv("PRODUCTS_TABLE"))
      .orElse("memecommerce-products");
  private static final String ENV_REGION
      = Optional.ofNullable(System.getenv("AWS_REGION"))
      .orElse("ap-northeast-2");
  private static final String ENV_ENDPOINT
      = System.getenv("DYNAMO_ENDPOINT");

  private static volatile ProductServiceV1 SINGLETON;

  private ProductServiceFactory() {}

  /** 프로덕션/람다 기본 조립 */
  public static ProductServiceV1 fromEnv() {
    if (SINGLETON == null) {
      synchronized (ProductServiceFactory.class) {
        if (SINGLETON == null) {
          SINGLETON = build(defaultEnhanced(), ENV_TABLE, Clock.systemUTC()); // ← Clock 주입
        }
      }
    }
    return SINGLETON;
  }

  public static ProductServiceV1 from(
      DynamoDbEnhancedClient enhanced, String tableName, Clock clock) {
    return build(enhanced, tableName, clock);
  }

  public static ProductServiceV1 from(
      DynamoDbEnhancedClient enhanced, String tableName) {
    return build(enhanced, tableName, Clock.systemUTC());
  }

  private static ProductServiceV1 build(
      DynamoDbEnhancedClient enhanced, String tableName, Clock clock) {
    ProductRepositoryV1 repo
        = new ProductRepositoryImplV1(enhanced, tableName);
    ProductFactory factory
        = new ProductFactory(clock);
    return new ProductServiceImplV1(factory, repo);
  }

  private static DynamoDbEnhancedClient defaultEnhanced() {
    var ddbBuilder = DynamoDbClient.builder()
        .region(Region.of(ENV_REGION))
        .credentialsProvider(DefaultCredentialsProvider.create());

    if (ENV_ENDPOINT != null && !ENV_ENDPOINT.isBlank()) {
      ddbBuilder.endpointOverride(URI.create(ENV_ENDPOINT));
    }
    return DynamoDbEnhancedClient.builder().dynamoDbClient(ddbBuilder.build()).build();
  }
}

package com.memecommerce.product.api.infra.factory;

import com.memecommerce.product.api.domain.service.ProductServiceImplV1;
import com.memecommerce.product.api.domain.service.ProductServiceV1;
import com.memecommerce.product.api.domain.repository.ProductRepositoryV1;
import com.memecommerce.product.api.infra.repository.ProductRepositoryImplV1;
import java.net.URI;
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

  /** 프로덕션/람다에서 주로 사용 */
  public static ProductServiceV1 fromEnv() {
    if (SINGLETON == null) {
      synchronized (ProductServiceFactory.class) {
        if (SINGLETON == null) {
          SINGLETON = build(defaultEnhanced(), ENV_TABLE);
        }
      }
    }
    return SINGLETON;
  }

  /** 테스트/커스텀 조립용 */
  public static ProductServiceV1 from(
      DynamoDbEnhancedClient enhanced, String tableName) {
    return build(enhanced, tableName);
  }

  private static ProductServiceV1 build(
      DynamoDbEnhancedClient enhanced, String tableName) {
    ProductRepositoryV1 repo
        = new ProductRepositoryImplV1(enhanced, tableName);
    return new ProductServiceImplV1(repo);
  }

  private static DynamoDbEnhancedClient defaultEnhanced() {
    var ddbBuilder = DynamoDbClient.builder()
        .region(Region.of(ENV_REGION))
        .credentialsProvider(DefaultCredentialsProvider.create());

    if (ENV_ENDPOINT != null && !ENV_ENDPOINT.isBlank()) {
      ddbBuilder.endpointOverride(URI.create(ENV_ENDPOINT)); // localstack/dynamodb-local
    }

    return DynamoDbEnhancedClient.builder()
        .dynamoDbClient(ddbBuilder.build())
        .build();
  }
}

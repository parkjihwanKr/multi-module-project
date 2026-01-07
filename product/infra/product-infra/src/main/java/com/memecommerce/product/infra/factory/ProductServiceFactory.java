package com.memecommerce.product.infra.factory;

import com.memecommerce.common.aws.AwsClients;
import com.memecommerce.product.domain.factory.ProductFactory;
import com.memecommerce.product.infra.repository.ProductRepositoryImplV1;
import com.memecommerce.product.infra.service.ProductServiceImplV1;
import com.memecommerce.product.port.repository.ProductRepositoryV1;
import com.memecommerce.product.port.service.ProductServiceV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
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

  public static ProductServiceV1 fromEnv() {
    if (SINGLETON == null) {
      synchronized (ProductServiceFactory.class) {
        if (SINGLETON == null)
          SINGLETON = build(AwsClients.ENH, AwsClients.DDB, ENV_TABLE, Clock.systemUTC());
      }
    }
    return SINGLETON;
  }

  private static ProductServiceV1 build(
      DynamoDbEnhancedClient enhanced, DynamoDbClient dynamoDbClient, String tableName, Clock clock) {

    ProductRepositoryV1 repo
        = new ProductRepositoryImplV1(enhanced, tableName, dynamoDbClient);
    ProductFactory factory
        = new ProductFactory(clock);
    return new ProductServiceImplV1(factory, repo);
  }
}

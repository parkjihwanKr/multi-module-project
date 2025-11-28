package com.memecommerce.product.infra.factory;

import com.memecommerce.product.domain.factory.ProductFactory;
import com.memecommerce.product.domain.repository.ProductRepositoryV1;
import com.memecommerce.product.domain.service.InventoryServiceV1;
import com.memecommerce.product.domain.service.ProductServiceV1;
import com.memecommerce.product.infra.repository.ProductRepositoryImplV1;
import com.memecommerce.product.infra.service.InventoryServiceImplV1;
import com.memecommerce.product.infra.service.ProductServiceImplV1;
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
  private static volatile InventoryServiceV1 SINGLETON_INVENTORY;

  private ProductServiceFactory() {}

  public static ProductServiceV1 fromEnv() {
    if (SINGLETON == null) {
      synchronized (ProductServiceFactory.class) {
        if (SINGLETON == null) {
          DynamoDbClient db = defaultDbClient();
          DynamoDbEnhancedClient enhanced = defaultEnhanced(db);
          SINGLETON = build(enhanced, db, ENV_TABLE, Clock.systemUTC());
        }
      }
    }
    return SINGLETON;
  }

  public static InventoryServiceV1 inventoryFromEnv(){
    if (SINGLETON_INVENTORY == null) {
      synchronized (ProductServiceFactory.class) {
        synchronized (ProductServiceFactory.class) {
          if (SINGLETON_INVENTORY == null) {
            DynamoDbClient db = defaultDbClient();
            DynamoDbEnhancedClient enhanced = defaultEnhanced(db);
            SINGLETON_INVENTORY = build(enhanced, db, ENV_TABLE);
          }
        }
      }
    }
    return SINGLETON_INVENTORY;
  }

  public static ProductServiceV1 from(
      DynamoDbEnhancedClient enhanced, DynamoDbClient dynamoDbClient,
      String tableName, Clock clock) {
    return build(enhanced, dynamoDbClient, tableName, clock);
  }

  public static ProductServiceV1 from(
      DynamoDbEnhancedClient enhanced, DynamoDbClient dynamoDbClient,
      String tableName) {
    return build(enhanced, dynamoDbClient, tableName, Clock.systemUTC());
  }

  private static ProductServiceV1 build(
      DynamoDbEnhancedClient enhanced, DynamoDbClient dynamoDbClient, String tableName, Clock clock) {

    ProductRepositoryV1 repo
        = new ProductRepositoryImplV1(enhanced, tableName, dynamoDbClient);
    ProductFactory factory
        = new ProductFactory(clock);
    return new ProductServiceImplV1(factory, repo);
  }

  private static InventoryServiceV1 build(
      DynamoDbEnhancedClient enhanced, DynamoDbClient dynamoDbClient, String tableName) {
    ProductRepositoryV1 repo
        = new ProductRepositoryImplV1(enhanced, tableName, dynamoDbClient);
    return new InventoryServiceImplV1(repo);
  }

  private static DynamoDbClient defaultDbClient(){
    var ddbBuilder = DynamoDbClient.builder()
        .region(Region.of(ENV_REGION))
        .credentialsProvider(DefaultCredentialsProvider.create());

    if (ENV_ENDPOINT != null && !ENV_ENDPOINT.isBlank()) {
      ddbBuilder.endpointOverride(URI.create(ENV_ENDPOINT));
    }
    return ddbBuilder.build();
  }

  private static DynamoDbEnhancedClient defaultEnhanced(DynamoDbClient client) {
    return DynamoDbEnhancedClient.builder().dynamoDbClient(client).build();
  }
}

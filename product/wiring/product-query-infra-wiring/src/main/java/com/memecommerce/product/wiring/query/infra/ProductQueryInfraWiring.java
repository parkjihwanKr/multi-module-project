package com.memecommerce.product.wiring.query.infra;

import com.memecommerce.product.infra.query.repository.ProductQueryRepositoryImplV1;
import com.memecommerce.product.infra.query.service.ProductQueryServiceImplV1;
import com.memecommerce.product.infra.query.validator.ProductQueryValidator;
import com.memecommerce.product.port.query.service.ProductQueryServiceV1;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class ProductQueryInfraWiring {
  private ProductQueryInfraWiring(){}
  private static final String PRODUCT_TABLE
      = Optional.ofNullable(System.getenv("PRODUCTS_TABLE"))
      .orElse("memeowhub-products");
  private static volatile ProductQueryServiceV1 cachedService;
  private static volatile ProductQueryRepositoryImplV1 cachedRepository;
  private static volatile ProductQueryValidator cachedValidator;
  public static ProductQueryServiceV1 service(DynamoDbClient dynamoDbClient){
    ProductQueryServiceV1 local = cachedService;
    if (local != null) {
      return local;
    }
    synchronized (ProductQueryInfraWiring.class) {
      if (cachedService == null) {
        cachedService = new ProductQueryServiceImplV1(repository(dynamoDbClient));
      }
      return cachedService;
    }
  }

  private static ProductQueryRepositoryImplV1 repository(DynamoDbClient dynamoDbClient) {
    ProductQueryRepositoryImplV1 local = cachedRepository;
    if (local != null) return local;

    synchronized (ProductQueryInfraWiring.class) {
      if (cachedRepository != null) return cachedRepository;
      cachedRepository = new ProductQueryRepositoryImplV1(PRODUCT_TABLE, dynamoDbClient, validator());
      return cachedRepository;
    }
  }

  private static ProductQueryValidator validator() {
    ProductQueryValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (ProductQueryInfraWiring.class) {
      if (cachedValidator != null) return cachedValidator;
      cachedValidator = new ProductQueryValidator();
      return cachedValidator;
    }
  }

}

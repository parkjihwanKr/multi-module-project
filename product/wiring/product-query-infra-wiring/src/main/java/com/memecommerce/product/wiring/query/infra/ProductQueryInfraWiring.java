package com.memecommerce.product.wiring.query.infra;

import com.memecommerce.product.infra.query.repository.ProductQueryRepositoryImplV1;
import com.memecommerce.product.infra.query.service.ProductQueryServiceImplV1;
import com.memecommerce.product.infra.query.validator.ProductQueryValidator;
import com.memecommerce.product.port.query.service.ProductQueryServiceV1;
import com.memecommerce.platform.wiring.LazyWiring;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class ProductQueryInfraWiring {
  private ProductQueryInfraWiring() {}

  private static final String PRODUCT_TABLE =
      Optional.ofNullable(System.getenv("PRODUCTS_TABLE")).orElse("memeowhub-products");
  private static final LazyWiring<ProductQueryServiceV1> cachedService =
      new LazyWiring<>(ProductQueryInfraWiring.class);
  private static final LazyWiring<ProductQueryRepositoryImplV1> cachedRepository =
      new LazyWiring<>(ProductQueryInfraWiring.class);
  private static final LazyWiring<ProductQueryValidator> cachedValidator =
      new LazyWiring<>(ProductQueryInfraWiring.class);

  public static ProductQueryServiceV1 service(DynamoDbClient dynamoDbClient) {
    return cachedService.get(() -> new ProductQueryServiceImplV1(repository(dynamoDbClient)));
  }

  private static ProductQueryRepositoryImplV1 repository(DynamoDbClient dynamoDbClient) {
    return cachedRepository.get(
        () -> new ProductQueryRepositoryImplV1(PRODUCT_TABLE, dynamoDbClient, validator()));
  }

  private static ProductQueryValidator validator() {
    return cachedValidator.get(() -> new ProductQueryValidator());
  }
}

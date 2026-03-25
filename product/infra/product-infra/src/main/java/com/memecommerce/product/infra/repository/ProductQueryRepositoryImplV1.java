package com.memecommerce.product.infra.repository;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.product.port.repository.ProductQueryRepositoryV1;
import java.util.Optional;
import software.amazon.awssdk.annotations.NotNull;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;

public class ProductQueryRepositoryImplV1 implements ProductQueryRepositoryV1 {

  private final DynamoDbTable<Product> productTable;

  public ProductQueryRepositoryImplV1(DynamoDbEnhancedClient enhanced, String tableName) {
    this.productTable = enhanced.table(
        tableName, TableSchema.fromImmutableClass(Product.class));
  }

  @Override
  public Optional<Product> findById(String productId) {
    // 1) productId 검증
    if (productId == null || productId.isEmpty())
      throw new ProductCustomException(ProductExceptionCode.NOT_FOUND);

    // 2) Optional 반환
    return Optional.ofNullable(productTable.getItem(keyOf(productId)));
  }

  @Override
  public Product create(@NotNull Product product){
    if (product == null)
      throw new ProductCustomException(ProductExceptionCode.NOT_FOUND);

    productTable.putItem(product);
    return product;
  }

  @Override
  public Product update(Product product) {
    if (product == null)
      throw new ProductCustomException(ProductExceptionCode.NOT_FOUND);

    productTable.updateItem(product);
    return product;
  }

  public Key keyOf(String partitionKey){
    return Key.builder().partitionValue(partitionKey).build();
  }
}

package com.memecommerce.product.infra.repository;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.repository.ProductRepositoryV1;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;

public class ProductRepositoryImplV1 implements ProductRepositoryV1 {

  private final DynamoDbTable<Product> table;

  public ProductRepositoryImplV1(
      DynamoDbEnhancedClient enhanced, String tableName) {
    this.table = enhanced.table(
        tableName, TableSchema.fromImmutableClass(Product.class));
  }

  @Override
  public void createOne(Product product, String userSub) {
    assertKeys(product.getId(), userSub);
    table.putItem(product);
  }

  private static void assertKeys(String productId, String sub) {
    if (productId == null || productId.isBlank())
      throw new IllegalArgumentException("productId is required");
    if (sub == null)
      throw new IllegalArgumentException("sub is required");
  }
}

package com.memecommerce.product.infra.repository;

import com.memecommerce.product.domain.repository.ProductRepositoryV1;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;

public class ProductRepositoryImplV1 implements ProductRepositoryV1 {

  private final DynamoDbEnhancedClient enhanced;
  private final String tableName;

  public ProductRepositoryImplV1(
      DynamoDbEnhancedClient enhanced, String tableName){
    this.enhanced = enhanced;
    this.tableName = tableName;
  }

  @Override
  public void createOne(){

  }
}

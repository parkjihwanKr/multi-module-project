package com.memecommerce.cart.infra.repository;

import com.memecommerce.cart.infra.validator.CartValidator;
import com.memecommerce.cart.port.repository.CartQueryRepositoryV1;
import java.util.Objects;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class CartQueryRepositoryImplV1 implements CartQueryRepositoryV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final CartValidator validator;

  public CartQueryRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String table, CartValidator validator) {
    this.dynamoDbClient = CartRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = CartRepositorySupport.requireTable(table);
    this.validator = Objects.requireNonNull(validator);
  }
}

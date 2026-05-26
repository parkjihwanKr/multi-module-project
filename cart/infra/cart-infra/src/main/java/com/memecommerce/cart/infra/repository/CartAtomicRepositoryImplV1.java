package com.memecommerce.cart.infra.repository;

import com.memecommerce.cart.infra.validator.CartValidator;
import com.memecommerce.cart.port.repository.CartAtomicRepositoryV1;
import java.util.Objects;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class CartAtomicRepositoryImplV1 implements CartAtomicRepositoryV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final CartValidator validator;

  public CartAtomicRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String table, CartValidator validator) {
    this.dynamoDbClient = CartRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = CartRepositorySupport.requireTable(table);
    this.validator = Objects.requireNonNull(validator);
  }
}

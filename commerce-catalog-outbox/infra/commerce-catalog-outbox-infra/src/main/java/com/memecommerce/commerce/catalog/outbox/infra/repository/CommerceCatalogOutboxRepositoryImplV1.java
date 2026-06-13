package com.memecommerce.commerce.catalog.outbox.infra.repository;

import com.memecommerce.commerce.catalog.outbox.infra.validator.CommerceCatalogOutboxValidator;
import com.memecommerce.commerce.catalog.outbox.port.repository.CommerceCatalogOutboxRepositoryV1;
import java.util.Objects;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class CommerceCatalogOutboxRepositoryImplV1 implements CommerceCatalogOutboxRepositoryV1 {
  private final String table;
  private final DynamoDbClient dynamoDbClient;
  private final CommerceCatalogOutboxValidator validator;

  public CommerceCatalogOutboxRepositoryImplV1(
      String table, DynamoDbClient dynamoDbClient, CommerceCatalogOutboxValidator validator) {
    this.table = CommerceCatalogOutboxRepositorySupport.requireTable(table);
    this.dynamoDbClient = CommerceCatalogOutboxRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.validator = Objects.requireNonNull(validator);
  }


}

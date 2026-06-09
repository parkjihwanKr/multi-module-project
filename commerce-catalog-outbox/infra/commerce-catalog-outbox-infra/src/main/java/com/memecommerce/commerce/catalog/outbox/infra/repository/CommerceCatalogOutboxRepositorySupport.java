package com.memecommerce.commerce.catalog.outbox.infra.repository;

import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogOutboxCustomException;
import com.memecommerce.commerce.catalog.outbox.domain.exception.CommerceCatalogOutboxExceptionCode;
import com.memecommerce.commerce.catalog.outbox.infra.constants.CommerceCatalogOutboxDdbSchema;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class CommerceCatalogOutboxRepositorySupport {
  private CommerceCatalogOutboxRepositorySupport(){}

  static String requireTable(String table) {
    if (table == null || table.isBlank()) {
      throw new CommerceCatalogOutboxCustomException(CommerceCatalogOutboxExceptionCode.CONFLICT);
    }
    return table;
  }

  static DynamoDbClient requireDynamoDbClient(DynamoDbClient dynamoDbClient) {
    if (dynamoDbClient == null) {
      throw new CommerceCatalogOutboxCustomException(CommerceCatalogOutboxExceptionCode.CONFLICT);
    }
    return dynamoDbClient;
  }

  static Map<String, AttributeValue> pk(String id) {
    if (id == null || id.isBlank()) {
      throw new CommerceCatalogOutboxCustomException(CommerceCatalogOutboxExceptionCode.NOT_FOUND);
    }
    return Map.of(CommerceCatalogOutboxDdbSchema.FIELD_ID, AttributeValue.fromS(id));
  }
}

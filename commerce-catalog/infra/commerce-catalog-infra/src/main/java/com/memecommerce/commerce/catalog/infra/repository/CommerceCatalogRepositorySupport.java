package com.memecommerce.commerce.catalog.infra.repository;

import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;
import com.memecommerce.commerce.catalog.infra.constants.CommerceCatalogDdbSchema;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class CommerceCatalogRepositorySupport {
  private CommerceCatalogRepositorySupport(){}

  static String requireTable(String table) {
    if (table == null || table.isBlank()) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.REQUIRED_DDB_TABLE);
    }
    return table;
  }

  static DynamoDbClient requireDynamoDbClient(DynamoDbClient dynamoDbClient) {
    if (dynamoDbClient == null) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.NOT_CONNECT_DDB_TABLE);
    }
    return dynamoDbClient;
  }

  static Map<String, AttributeValue> pk(String id) {
    if (id == null || id.isBlank()) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.NOT_FOUND);
    }
    return Map.of(CommerceCatalogDdbSchema.FIELD_ID, AttributeValue.fromS(id));
  }
}

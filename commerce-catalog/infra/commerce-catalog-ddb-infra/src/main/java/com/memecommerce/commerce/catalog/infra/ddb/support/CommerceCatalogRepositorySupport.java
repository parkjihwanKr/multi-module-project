package com.memecommerce.commerce.catalog.infra.ddb.support;

import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;
import com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class CommerceCatalogRepositorySupport {
  private CommerceCatalogRepositorySupport(){}

  public static String requireTable(String table) {
    if (table == null || table.isBlank()) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.REQUIRED_DDB_TABLE);
    }
    return table;
  }

  public static DynamoDbClient requireDynamoDbClient(DynamoDbClient dynamoDbClient) {
    if (dynamoDbClient == null) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.NOT_CONNECT_DDB_TABLE);
    }
    return dynamoDbClient;
  }

  public static Map<String, AttributeValue> pk(String id) {
    if (id == null || id.isBlank()) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.NOT_FOUND);
    }
    return Map.of(CommerceCatalogDdbSchema.FIELD_ID, AttributeValue.fromS(id));
  }
}

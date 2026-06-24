package com.memecommerce.product.infra.ddb.support;

import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.product.infra.ddb.schema.ProductDdbSchema;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class ProductRepositorySupport {
  private ProductRepositorySupport(){}
    public static String requireTable(String table) {
      if (table == null || table.isBlank())
        throw new ProductCustomException(ProductExceptionCode.REQUIRED_TABLE);
    return table;
  }

  public static DynamoDbClient requireDynamoDbClient(DynamoDbClient dynamoDbClient) {
    if (dynamoDbClient == null)
      throw new ProductCustomException(ProductExceptionCode.REQUIRED_DDB_CLIENT);
    return dynamoDbClient;
  }

  public static Map<String, AttributeValue> pk(String id) {
    if (id == null || id.isBlank())
      throw new ProductCustomException(ProductExceptionCode.INVALID_ARGUMENT, "id");
    return Map.of(ProductDdbSchema.FIELD_ID, AttributeValue.fromS(id));
  }
}

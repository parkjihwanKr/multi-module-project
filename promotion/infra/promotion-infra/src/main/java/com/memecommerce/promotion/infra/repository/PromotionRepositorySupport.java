package com.memecommerce.promotion.infra.repository;

import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.infra.constants.PromotionDdbExpressions;
import com.memecommerce.promotion.infra.constants.PromotionDdbSchema;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class PromotionRepositorySupport {
  private PromotionRepositorySupport(){}

  static String requireTable(String table) {
    if (table == null || table.isBlank()) {
      throw new PromotionCustomException(PromotionExceptionCode.REQUIRED_TABLE, "table");
    }
    return table;
  }

  static DynamoDbClient requireDynamoDbClient(DynamoDbClient dynamoDbClient) {
    if (dynamoDbClient == null) {
      throw new PromotionCustomException(PromotionExceptionCode.REQUIRED_DDB_CLIENT, "ddbClient");
    }
    return dynamoDbClient;
  }

  static Map<String, AttributeValue> pk(String id) {
    if (id == null || id.isBlank()) {
      throw new PromotionCustomException(PromotionExceptionCode.NOT_FOUND);
    }
    return Map.of(PromotionDdbSchema.FIELD_ID, AttributeValue.fromS(id));
  }
}

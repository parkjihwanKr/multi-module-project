package com.memecommerce.emoji.entitlement.infra.ddb.support;

import com.memecommerce.emoji.entitlement.domain.exception.EmojiEntitlementCustomException;
import com.memecommerce.emoji.entitlement.domain.exception.EmojiEntitlementExceptionCode;
import com.memecommerce.emoji.entitlement.infra.ddb.schema.EmojiEntitlementOutboxDdbSchema;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class EmojiEntitlementOutboxRepositorySupport {
  private EmojiEntitlementOutboxRepositorySupport(){}
  public static String requireTable(String table) {
    if (table == null || table.isBlank())
      throw new EmojiEntitlementCustomException(EmojiEntitlementExceptionCode.REQUIRED_TABLE);
    return table;
  }

  public static DynamoDbClient requireDynamoDbClient(DynamoDbClient dynamoDbClient) {
    if (dynamoDbClient == null)
      throw new EmojiEntitlementCustomException(EmojiEntitlementExceptionCode.REQUIRED_DDB_CLIENT);
    return dynamoDbClient;
  }

  public static Map<String, AttributeValue> pk(String id) {
    if (id == null || id.isBlank())
      throw new EmojiEntitlementCustomException(EmojiEntitlementExceptionCode.INVALID_ARGUMENT, "id");
    return Map.of(EmojiEntitlementOutboxDdbSchema.FIELD_ID, AttributeValue.fromS(id));
  }
}

package com.memecommerce.memeemoji.enetitlement.infra.ddb.support;

import com.memecommerce.memeemoji.enetitlement.infra.ddb.schema.MemeEmojiEntitlementDdbSchema;
import com.memecommerce.memeemoji.enetitlement.infra.ddb.schema.MemeEmojiEntitlementOutboxDdbSchema;
import com.memecommerce.memeemoji.entitlement.domain.exception.MemeEmojiEntitlementCustomException;
import com.memecommerce.memeemoji.entitlement.domain.exception.MemeEmojiEntitlementExceptionCode;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class MemeEmojiEntitlementRepositorySupport {
  private MemeEmojiEntitlementRepositorySupport(){}

  public static String requireTable(String table) {
    if (table == null || table.isBlank())
      throw new MemeEmojiEntitlementCustomException(MemeEmojiEntitlementExceptionCode.REQUIRED_TABLE);
    return table;
  }

  public static DynamoDbClient requireDynamoDbClient(DynamoDbClient dynamoDbClient) {
    if (dynamoDbClient == null)
      throw new MemeEmojiEntitlementCustomException(MemeEmojiEntitlementExceptionCode.REQUIRED_DDB_CLIENT);
    return dynamoDbClient;
  }

  public static Map<String, AttributeValue> pk(String id) {
    if (id == null || id.isBlank())
      throw new MemeEmojiEntitlementCustomException(MemeEmojiEntitlementExceptionCode.INVALID_ARGUMENT, "id");
    return Map.of(MemeEmojiEntitlementDdbSchema.FIELD_ID, AttributeValue.fromS(id));
  }

  public static Map<String, AttributeValue> outboxPk(String id) {
    if (id == null || id.isBlank())
      throw new MemeEmojiEntitlementCustomException(MemeEmojiEntitlementExceptionCode.INVALID_ARGUMENT, "id");
    return Map.of(MemeEmojiEntitlementOutboxDdbSchema.FIELD_ID, AttributeValue.fromS(id));
  }
}

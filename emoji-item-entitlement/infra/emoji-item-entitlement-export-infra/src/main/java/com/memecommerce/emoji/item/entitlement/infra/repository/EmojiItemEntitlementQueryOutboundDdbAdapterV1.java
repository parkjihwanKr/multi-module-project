package com.memecommerce.emoji.item.entitlement.infra.repository;

import com.memecommerce.emoji.item.entitlement.domain.entity.EmojiItemEntitlementStatus;
import com.memecommerce.emoji.item.entitlement.infra.ddb.schema.EmojiItemEntitlementDdbSchema;
import com.memecommerce.emoji.item.entitlement.port.EmojiItemEntitlementQueryOutboundPortV1;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;

public final class EmojiItemEntitlementQueryOutboundDdbAdapterV1
    implements EmojiItemEntitlementQueryOutboundPortV1 {
  private final DynamoDbClient dynamoDb;
  private final String table;

  public EmojiItemEntitlementQueryOutboundDdbAdapterV1(DynamoDbClient dynamoDb, String table) {
    this.dynamoDb = dynamoDb;
    this.table = table;
  }

  @Override
  public boolean isOwned(String entitlementId, String userSub, String itemType, String itemId) {
    if (entitlementId == null || entitlementId.isBlank()) return false;
    Map<String, AttributeValue> item = dynamoDb.getItem(GetItemRequest.builder().tableName(table)
        .key(Map.of(EmojiItemEntitlementDdbSchema.FIELD_ID, AttributeValue.fromS(entitlementId)))
        .consistentRead(true).build()).item();
    return item != null
        && matches(item, EmojiItemEntitlementDdbSchema.FIELD_USER_SUB, userSub)
        && matches(item, EmojiItemEntitlementDdbSchema.FIELD_ITEM_TYPE, itemType)
        && matches(item, EmojiItemEntitlementDdbSchema.FIELD_ITEM_ID, itemId)
        && matches(item, EmojiItemEntitlementDdbSchema.FIELD_STATUS, EmojiItemEntitlementStatus.OWNED.getCode());
  }

  private static boolean matches(Map<String, AttributeValue> item, String field, String expected) {
    AttributeValue value = item.get(field);
    return value != null && expected != null && expected.equals(value.s());
  }
}

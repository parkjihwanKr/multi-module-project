package com.memecommerce.emoji.item.entitlement.infra.repository;

import com.memecommerce.emoji.item.entitlement.domain.entity.EmojiItemEntitlement;
import com.memecommerce.emoji.item.entitlement.domain.entity.EmojiItemEntitlementStatus;
import com.memecommerce.emoji.item.entitlement.domain.entity.EmojiItemEntitlementType;
import com.memecommerce.emoji.item.entitlement.infra.ddb.schema.EmojiItemEntitlementDdbSchema;
import com.memecommerce.emoji.item.entitlement.infra.support.EmojiItemEntitlementRepositorySupport;
import com.memecommerce.emoji.item.entitlement.port.usecase.command.GrantPurchasedEmojiItemEntitlementCommand;
import com.memecommerce.emoji.item.entitlement.port.usecase.command.MarkRefundingEmojiItemEntitlementCommand;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

public class EmojiItemEntitlementCommandOutboundDdbAdapterV1 {
  private static final String ID_PREFIX = "EMOJI_ITEM_ENTITLEMENT#";
  private final DynamoDbClient dynamoDbClient;
  private final String table;

  public EmojiItemEntitlementCommandOutboundDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String table) {
    this.dynamoDbClient = EmojiItemEntitlementRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = EmojiItemEntitlementRepositorySupport.requireTable(table);
  }

  public void grantIfAbsent(GrantPurchasedEmojiItemEntitlementCommand command, Instant now) {
    EmojiItemEntitlementType type = EmojiItemEntitlementType.fromCode(command.getItemType());
    try {
      dynamoDbClient.putItem(PutItemRequest.builder().tableName(table).item(item(command, type, now))
          .conditionExpression("attribute_not_exists(#id)")
          .expressionAttributeNames(Map.of("#id", EmojiItemEntitlementDdbSchema.FIELD_ID)).build());
    } catch (ConditionalCheckFailedException ignored) {
      // 동일 주문의 재수신은 이미 소유권을 부여한 것으로 간주한다.
    }
  }

  public void markRefundingIfOwned(MarkRefundingEmojiItemEntitlementCommand command, Instant now) {
    EmojiItemEntitlementType type = EmojiItemEntitlementType.fromCode(command.itemType());
    try {
      dynamoDbClient.updateItem(UpdateItemRequest.builder().tableName(table)
          .key(Map.of(EmojiItemEntitlementDdbSchema.FIELD_ID, AttributeValue.fromS(idOf(command.orderId()))))
          .updateExpression("SET #status = :next, #userSubStatus = :userSubStatus, #userSubStatusType = :userSubStatusType, #refundIdempotencyKey = :idempotencyKey, #updatedAt = :now, #refundRequestedAt = :now ADD #ver :one")
          .conditionExpression("attribute_exists(#id) AND #status = :owned")
          .expressionAttributeNames(Map.of("#id", EmojiItemEntitlementDdbSchema.FIELD_ID,
              "#status", EmojiItemEntitlementDdbSchema.FIELD_STATUS,
              "#userSubStatus", EmojiItemEntitlementDdbSchema.FIELD_USER_SUB_STATUS,
              "#userSubStatusType", EmojiItemEntitlementDdbSchema.FIELD_USER_SUB_STATUS_TYPE,
              "#refundIdempotencyKey", EmojiItemEntitlementDdbSchema.FIELD_REFUND_IDEMPOTENCY_KEY,
              "#updatedAt", EmojiItemEntitlementDdbSchema.FIELD_UPDATED_AT,
              "#refundRequestedAt", EmojiItemEntitlementDdbSchema.FIELD_REFUND_REQUESTED_AT,
              "#ver", EmojiItemEntitlementDdbSchema.FIELD_VER))
          .expressionAttributeValues(Map.of(":owned", AttributeValue.fromS(EmojiItemEntitlementStatus.OWNED.getCode()),
              ":next", AttributeValue.fromS(EmojiItemEntitlementStatus.REFUNDING.getCode()),
              ":userSubStatus", AttributeValue.fromS(EmojiItemEntitlement.userSubStatusOf(command.userSub(), EmojiItemEntitlementStatus.REFUNDING)),
              ":userSubStatusType", AttributeValue.fromS(EmojiItemEntitlement.userSubStatusTypeOf(command.userSub(), EmojiItemEntitlementStatus.REFUNDING, type)),
              ":idempotencyKey", AttributeValue.fromS(command.idempotencyKey()),
              ":now", AttributeValue.fromN(Long.toString(now.toEpochMilli())), ":one", AttributeValue.fromN("1")))
          .build());
    } catch (ConditionalCheckFailedException ignored) {
      // 재시도 또는 이미 환불 처리된 소유권은 성공으로 간주한다.
    }
  }

  private static Map<String, AttributeValue> item(GrantPurchasedEmojiItemEntitlementCommand command,
      EmojiItemEntitlementType type, Instant now) {
    Map<String, AttributeValue> item = new HashMap<>();
    put(item, EmojiItemEntitlementDdbSchema.FIELD_ID, idOf(command.getEntitlementKey()));
    put(item, EmojiItemEntitlementDdbSchema.FIELD_USER_SUB, command.getUserSub());
    put(item, EmojiItemEntitlementDdbSchema.FIELD_ITEM_TYPE, type.getCode());
    put(item, EmojiItemEntitlementDdbSchema.FIELD_ITEM_ID, command.getItemId());
    put(item, EmojiItemEntitlementDdbSchema.FIELD_ENTITLEMENT_ID, idOf(command.getEntitlementKey()));
    put(item, EmojiItemEntitlementDdbSchema.FIELD_ORDER_ID, command.getOrderId());
    put(item, EmojiItemEntitlementDdbSchema.FIELD_PAYMENT_ID, command.getPaymentId());
    put(item, EmojiItemEntitlementDdbSchema.FIELD_NAME, command.getName());
    put(item, EmojiItemEntitlementDdbSchema.FIELD_DESCRIPTION, command.getDescription());
    put(item, EmojiItemEntitlementDdbSchema.FIELD_EMOJI_ITEM_COVER_IMAGE_KEY, command.getEmojiItemCoverImageKey());
    putStringList(item, EmojiItemEntitlementDdbSchema.FIELD_EMOJI_ITEM_IMAGE_KEY_LIST, command.getEmojiItemImageKeyList());
    putBoolean(item, EmojiItemEntitlementDdbSchema.FIELD_IS_DERIVATIVE, command.getIsDerivative());
    put(item, EmojiItemEntitlementDdbSchema.FIELD_STATUS, EmojiItemEntitlementStatus.OWNED.getCode());
    put(item, EmojiItemEntitlementDdbSchema.FIELD_USER_SUB_STATUS,
        EmojiItemEntitlement.userSubStatusOf(command.getUserSub(), EmojiItemEntitlementStatus.OWNED));
    put(item, EmojiItemEntitlementDdbSchema.FIELD_USER_SUB_STATUS_TYPE,
        EmojiItemEntitlement.userSubStatusTypeOf(command.getUserSub(), EmojiItemEntitlementStatus.OWNED, type));
    putNumber(item, EmojiItemEntitlementDdbSchema.FIELD_PURCHASED_AT, now.toEpochMilli());
    put(item, EmojiItemEntitlementDdbSchema.FIELD_PURCHASE_IDEMPOTENCY_KEY, command.getIdempotencyKey());
    putNumber(item, EmojiItemEntitlementDdbSchema.FIELD_CREATED_AT, now.toEpochMilli());
    putNumber(item, EmojiItemEntitlementDdbSchema.FIELD_UPDATED_AT, now.toEpochMilli());
    item.put(EmojiItemEntitlementDdbSchema.FIELD_VER, AttributeValue.fromN("0"));
    return item;
  }

  private static String idOf(String orderId) { return ID_PREFIX + orderId; }
  private static void put(Map<String, AttributeValue> item, String key, String value) {
    if (value != null && !value.isBlank()) item.put(key, AttributeValue.fromS(value));
  }

  private static void putStringList(Map<String, AttributeValue> item, String key, List<String> values) {
    item.put(key, AttributeValue.fromL(values.stream()
        .filter(value -> value != null && !value.isBlank())
        .map(AttributeValue::fromS)
        .toList()));
  }

  private static void putNumber(Map<String, AttributeValue> item, String key, long value) {
    item.put(key, AttributeValue.fromN(Long.toString(value)));
  }

  private static void putBoolean(Map<String, AttributeValue> item, String key, Boolean value) {
    if (value != null) item.put(key, AttributeValue.fromBool(value));
  }
}

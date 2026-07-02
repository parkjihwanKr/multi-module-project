package com.memecommerce.memeemoji.entitlement.infra.repsitory;

import com.memecommerce.memeemoji.enetitlement.infra.ddb.schema.MemeEmojiEntitlementDdbSchema;
import com.memecommerce.memeemoji.enetitlement.infra.ddb.support.MemeEmojiEntitlementRepositorySupport;
import com.memecommerce.memeemoji.entitlement.domain.entity.MemeEmojiEntitlement;
import com.memecommerce.memeemoji.entitlement.domain.entity.MemeEmojiEntitlementStatus;
import com.memecommerce.memeemoji.entitlement.domain.entity.MemeEmojiPackRefundReason;
import com.memecommerce.memeemoji.entitlement.infra.validator.MemeEmojiEntitlementValidator;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;

public class MemeEmojiEntitlementCommandDdbAdapterV1 {
  private static final String NAME_STATUS = "#status";
  private static final String NAME_USER_SUB_STATUS = "#userSubStatus";
  private static final String NAME_REFUND_REQUESTED_AT = "#refundRequestedAt";
  private static final String NAME_REFUNDED_AT = "#refundedAt";
  private static final String NAME_REFUND_REASON = "#refundReason";
  private static final String NAME_REFUND_IDEMPOTENCY_KEY = "#refundIdempotencyKey";
  private static final String NAME_UPDATED_AT = "#updatedAt";
  private static final String NAME_VER = "#ver";
  private static final String VALUE_OWNED = ":owned";
  private static final String VALUE_REFUNDING = ":refunding";
  private static final String VALUE_REFUNDED = ":refunded";
  private static final String VALUE_STATUS = ":status";
  private static final String VALUE_USER_STATUS = ":userStatus";
  private static final String VALUE_REASON = ":reason";
  private static final String VALUE_REFUND_IDEMPOTENCY_KEY = ":refundIdempotencyKey";
  private static final String VALUE_NOW = ":now";
  private static final String VALUE_ONE = ":one";

  private final DynamoDbClient dynamoDbClient;
  private final String table;

  public MemeEmojiEntitlementCommandDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String table, MemeEmojiEntitlementValidator validator) {
    this.dynamoDbClient = MemeEmojiEntitlementRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = MemeEmojiEntitlementRepositorySupport.requireTable(table);
  }

  public MemeEmojiEntitlement markRefunding(
      String orderId, String userSub, String refundReason, String refundIdempotencyKey, Instant now) {
    return updateRefundStatus(
        orderId,
        userSub,
        refundReason,
        refundIdempotencyKey,
        now,
        MemeEmojiEntitlementStatus.REFUNDING,
        updateMarkRefunding(),
        conditionCanMarkRefunding(),
        refundingNames());
  }

  public MemeEmojiEntitlement markRefunded(
      String orderId, String userSub, String refundReason, String refundIdempotencyKey, Instant now) {
    return updateRefundStatus(
        orderId,
        userSub,
        refundReason,
        refundIdempotencyKey,
        now,
        MemeEmojiEntitlementStatus.REFUNDED,
        updateMarkRefunded(),
        conditionCanMarkRefunded(),
        refundedNames());
  }

  private MemeEmojiEntitlement updateRefundStatus(
      String orderId,
      String userSub,
      String refundReason,
      String refundIdempotencyKey,
      Instant now,
      MemeEmojiEntitlementStatus nextStatus,
      String updateExpression,
      String conditionExpression,
      Map<String, String> expressionNames) {
    var response =
        dynamoDbClient.updateItem(
            u ->
                u.tableName(table)
                    .key(MemeEmojiEntitlementRepositorySupport.pk(MemeEmojiEntitlement.idOf(orderId)))
                    .updateExpression(updateExpression)
                    .conditionExpression(conditionExpression)
                    .expressionAttributeNames(expressionNames)
                    .expressionAttributeValues(
                        values(userSub, refundReason, refundIdempotencyKey, now, nextStatus))
                    .returnValues(ReturnValue.ALL_NEW));
    return toDomain(response.attributes());
  }

  private static String updateMarkRefunding() {
    return "SET " + NAME_STATUS + " = " + VALUE_STATUS
        + ", " + NAME_USER_SUB_STATUS + " = " + VALUE_USER_STATUS
        + ", " + NAME_REFUND_REQUESTED_AT + " = " + VALUE_NOW
        + ", " + NAME_REFUND_REASON + " = " + VALUE_REASON
        + ", " + NAME_REFUND_IDEMPOTENCY_KEY + " = " + VALUE_REFUND_IDEMPOTENCY_KEY
        + ", " + NAME_UPDATED_AT + " = " + VALUE_NOW
        + ", " + NAME_VER + " = " + NAME_VER + " + " + VALUE_ONE;
  }

  private static String updateMarkRefunded() {
    return "SET " + NAME_STATUS + " = " + VALUE_STATUS
        + ", " + NAME_USER_SUB_STATUS + " = " + VALUE_USER_STATUS
        + ", " + NAME_REFUNDED_AT + " = " + VALUE_NOW
        + ", " + NAME_REFUND_REASON + " = " + VALUE_REASON
        + ", " + NAME_REFUND_IDEMPOTENCY_KEY + " = " + VALUE_REFUND_IDEMPOTENCY_KEY
        + ", " + NAME_UPDATED_AT + " = " + VALUE_NOW
        + ", " + NAME_VER + " = " + NAME_VER + " + " + VALUE_ONE;
  }

  private static String conditionCanMarkRefunding() {
    return NAME_STATUS + " IN (" + VALUE_OWNED + ", " + VALUE_REFUNDING + ", " + VALUE_REFUNDED + ")";
  }

  private static String conditionCanMarkRefunded() {
    return NAME_STATUS + " IN (" + VALUE_REFUNDING + ", " + VALUE_REFUNDED + ")";
  }

  private static Map<String, String> refundingNames() {
    Map<String, String> names = new HashMap<>();
    names.put(NAME_STATUS, MemeEmojiEntitlementDdbSchema.FIELD_STATUS);
    names.put(NAME_USER_SUB_STATUS, MemeEmojiEntitlementDdbSchema.FIELD_USER_SUB_STATUS);
    names.put(NAME_REFUND_REQUESTED_AT, MemeEmojiEntitlementDdbSchema.FIELD_REFUND_REQUESTED_AT);
    names.put(NAME_REFUND_REASON, MemeEmojiEntitlementDdbSchema.FIELD_REFUND_REASON);
    names.put(NAME_REFUND_IDEMPOTENCY_KEY, MemeEmojiEntitlementDdbSchema.FIELD_REFUND_IDEMPOTENCY_KEY);
    names.put(NAME_UPDATED_AT, MemeEmojiEntitlementDdbSchema.FIELD_UPDATED_AT);
    names.put(NAME_VER, MemeEmojiEntitlementDdbSchema.FIELD_VER);
    return names;
  }

  private static Map<String, String> refundedNames() {
    Map<String, String> names = new HashMap<>();
    names.put(NAME_STATUS, MemeEmojiEntitlementDdbSchema.FIELD_STATUS);
    names.put(NAME_USER_SUB_STATUS, MemeEmojiEntitlementDdbSchema.FIELD_USER_SUB_STATUS);
    names.put(NAME_REFUNDED_AT, MemeEmojiEntitlementDdbSchema.FIELD_REFUNDED_AT);
    names.put(NAME_REFUND_REASON, MemeEmojiEntitlementDdbSchema.FIELD_REFUND_REASON);
    names.put(NAME_REFUND_IDEMPOTENCY_KEY, MemeEmojiEntitlementDdbSchema.FIELD_REFUND_IDEMPOTENCY_KEY);
    names.put(NAME_UPDATED_AT, MemeEmojiEntitlementDdbSchema.FIELD_UPDATED_AT);
    names.put(NAME_VER, MemeEmojiEntitlementDdbSchema.FIELD_VER);
    return names;
  }

  private static Map<String, AttributeValue> values(
      String userSub,
      String refundReason,
      String refundIdempotencyKey,
      Instant now,
      MemeEmojiEntitlementStatus nextStatus) {
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(VALUE_OWNED, s(MemeEmojiEntitlementStatus.OWNED.getCode()));
    values.put(VALUE_REFUNDING, s(MemeEmojiEntitlementStatus.REFUNDING.getCode()));
    values.put(VALUE_REFUNDED, s(MemeEmojiEntitlementStatus.REFUNDED.getCode()));
    values.put(VALUE_STATUS, s(nextStatus.getCode()));
    values.put(VALUE_USER_STATUS, s(MemeEmojiEntitlement.userSubStatusOf(userSub, nextStatus)));
    values.put(VALUE_REASON, s(refundReason));
    values.put(VALUE_REFUND_IDEMPOTENCY_KEY, s(refundIdempotencyKey));
    values.put(VALUE_NOW, s(now.toString()));
    values.put(VALUE_ONE, AttributeValue.fromN("1"));
    return values;
  }

  private static MemeEmojiEntitlement toDomain(Map<String, AttributeValue> item) {
    return MemeEmojiEntitlement.builder()
        .id(readS(item, MemeEmojiEntitlementDdbSchema.FIELD_ID))
        .userSub(readS(item, MemeEmojiEntitlementDdbSchema.FIELD_USER_SUB))
        .memeEmojiPackId(readS(item, MemeEmojiEntitlementDdbSchema.FIELD_MEME_EMOJI_PACK_ID))
        .orderId(readS(item, MemeEmojiEntitlementDdbSchema.FIELD_ORDER_ID))
        .paymentId(readS(item, MemeEmojiEntitlementDdbSchema.FIELD_PAYMENT_ID))
        .status(MemeEmojiEntitlementStatus.fromCode(readS(item, MemeEmojiEntitlementDdbSchema.FIELD_STATUS)))
        .purchasedAt(readInstant(item, MemeEmojiEntitlementDdbSchema.FIELD_PURCHASED_AT))
        .refundRequestedAt(readInstant(item, MemeEmojiEntitlementDdbSchema.FIELD_REFUND_REQUESTED_AT))
        .refundedAt(readInstant(item, MemeEmojiEntitlementDdbSchema.FIELD_REFUNDED_AT))
        .memeEmojiPackRefundReason(
            MemeEmojiPackRefundReason.fromCode(readS(item, MemeEmojiEntitlementDdbSchema.FIELD_REFUND_REASON)))
        .purchaseIdempotencyKey(readS(item, MemeEmojiEntitlementDdbSchema.FIELD_PURCHASE_IDEMPOTENCY_KEY))
        .refundIdempotencyKey(readS(item, MemeEmojiEntitlementDdbSchema.FIELD_REFUND_IDEMPOTENCY_KEY))
        .createdAt(readInstant(item, MemeEmojiEntitlementDdbSchema.FIELD_CREATED_AT))
        .updatedAt(readInstant(item, MemeEmojiEntitlementDdbSchema.FIELD_UPDATED_AT))
        .ver(readLong(item, MemeEmojiEntitlementDdbSchema.FIELD_VER))
        .build();
  }

  private static AttributeValue s(String value) {
    return AttributeValue.fromS(value == null ? "" : value);
  }

  private static String readS(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue value = item.get(fieldName);
    return value == null ? null : value.s();
  }

  private static Instant readInstant(Map<String, AttributeValue> item, String fieldName) {
    String value = readS(item, fieldName);
    return value == null || value.isBlank() ? null : Instant.parse(value);
  }

  private static Long readLong(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue value = item.get(fieldName);
    return value == null || value.n() == null || value.n().isBlank()
        ? null
        : Long.parseLong(value.n());
  }
}

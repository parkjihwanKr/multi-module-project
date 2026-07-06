package com.memecommerce.emoji.entitlement.infra.event.export.repository;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.entitlement.domain.entity.EmojiEntitlement;
import com.memecommerce.emoji.entitlement.domain.entity.EmojiEntitlementStatus;
import com.memecommerce.emoji.entitlement.domain.entity.EmojiPackRefundReason;
import com.memecommerce.emoji.entitlement.export.usecase.query.GetEmojiEntitlementSummaryPageQuery;
import com.memecommerce.emoji.entitlement.infra.ddb.constants.EmojiEntitlementDdbExpressions;
import com.memecommerce.emoji.entitlement.infra.ddb.constants.EmojiEntitlementDdbTokens;
import com.memecommerce.emoji.entitlement.infra.ddb.schema.EmojiEntitlementDdbSchema;
import com.memecommerce.emoji.entitlement.infra.ddb.support.EmojiEntitlementOutboxRepositorySupport;
import com.memecommerce.platform.aws.ddb.codec.CursorCodec;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

public class EmojiEntitlementQueryDdbAdapterV1 {
  private static final int MY_SUMMARY_PAGE_SIZE = 10;

  private final DynamoDbClient dynamoDbClient;
  private final String table;

  public EmojiEntitlementQueryDdbAdapterV1(DynamoDbClient dynamoDbClient, String table) {
    this.dynamoDbClient = EmojiEntitlementOutboxRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = EmojiEntitlementOutboxRepositorySupport.requireTable(table);
  }

  public PageResult<EmojiEntitlement> getMySummaryPage(
      GetEmojiEntitlementSummaryPageQuery query) {
    validate(query);

    Map<String, AttributeValue> exclusiveStartKey =
        query.getPageRequest() == null
            ? Map.of()
            : CursorCodec.decode(query.getPageRequest().getCursor());

    QueryResponse response = dynamoDbClient.query(
        buildGetMySummaryPageRequest(query, exclusiveStartKey));

    List<EmojiEntitlement> items = response.items().stream()
        .map(EmojiEntitlementQueryDdbAdapterV1::toDomain)
        .toList();

    String nextCursor = CursorCodec.encode(response.lastEvaluatedKey());
    return PageResult.of(items, nextCursor, nextCursor != null);
  }

  private QueryRequest buildGetMySummaryPageRequest(
      GetEmojiEntitlementSummaryPageQuery query,
      Map<String, AttributeValue> exclusiveStartKey) {
    QueryRequest.Builder builder = QueryRequest.builder()
        .tableName(table)
        .indexName(EmojiEntitlementDdbSchema.INDEX_USER_SUB_STATUS_PURCHASED_AT)
        .keyConditionExpression(EmojiEntitlementDdbExpressions.conditionUserSubStatusEquals())
        .expressionAttributeNames(expressionAttributeNames())
        .expressionAttributeValues(expressionAttributeValues(query))
        .scanIndexForward(false)
        .limit(MY_SUMMARY_PAGE_SIZE);

    if (exclusiveStartKey != null && !exclusiveStartKey.isEmpty()) {
      builder.exclusiveStartKey(exclusiveStartKey);
    }

    return builder.build();
  }

  private static void validate(GetEmojiEntitlementSummaryPageQuery query) {
    if (query == null) {
      throw new IllegalArgumentException("query must not be null");
    }
    if (query.getUserSub() == null || query.getUserSub().isBlank()) {
      throw new IllegalArgumentException("userSub must not be blank");
    }
  }

  private static Map<String, String> expressionAttributeNames() {
    return Map.of(
        EmojiEntitlementDdbTokens.NAME_USER_SUB_STATUS,
        EmojiEntitlementDdbSchema.FIELD_USER_SUB_STATUS);
  }

  private static Map<String, AttributeValue> expressionAttributeValues(
      GetEmojiEntitlementSummaryPageQuery query) {
    return Map.of(
        EmojiEntitlementDdbTokens.VALUE_USER_SUB_STATUS,
        AttributeValue.fromS(
            EmojiEntitlement.userSubStatusOf(query.getUserSub(), EmojiEntitlementStatus.OWNED)));
  }

  private static EmojiEntitlement toDomain(Map<String, AttributeValue> item) {
    return EmojiEntitlement.builder()
        .id(readS(item, EmojiEntitlementDdbSchema.FIELD_ID))
        .userSub(readS(item, EmojiEntitlementDdbSchema.FIELD_USER_SUB))
        .emojiPackId(readS(item, EmojiEntitlementDdbSchema.FIELD_EMOJI_PACK_ID))
        .orderId(readS(item, EmojiEntitlementDdbSchema.FIELD_ORDER_ID))
        .paymentId(readS(item, EmojiEntitlementDdbSchema.FIELD_PAYMENT_ID))
        .status(EmojiEntitlementStatus.fromCode(readS(item, EmojiEntitlementDdbSchema.FIELD_STATUS)))
        .purchasedAt(readInstant(item, EmojiEntitlementDdbSchema.FIELD_PURCHASED_AT))
        .refundRequestedAt(readInstant(item, EmojiEntitlementDdbSchema.FIELD_REFUND_REQUESTED_AT))
        .refundedAt(readInstant(item, EmojiEntitlementDdbSchema.FIELD_REFUNDED_AT))
        .emojiPackRefundReason(
            EmojiPackRefundReason.fromCode(readS(item, EmojiEntitlementDdbSchema.FIELD_REFUND_REASON)))
        .idempotencyKey(readS(item, EmojiEntitlementDdbSchema.FIELD_IDEMPOTENCY_KEY))
        .createdAt(readInstant(item, EmojiEntitlementDdbSchema.FIELD_CREATED_AT))
        .updatedAt(readInstant(item, EmojiEntitlementDdbSchema.FIELD_UPDATED_AT))
        .ver(readLong(item, EmojiEntitlementDdbSchema.FIELD_VER))
        .build();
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

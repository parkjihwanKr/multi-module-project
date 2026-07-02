package com.memecommerce.memeemoji.entitlement.infra.repsitory;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.memeemoji.enetitlement.infra.ddb.constants.MemeEmojiEntitlementDdbExpressions;
import com.memecommerce.memeemoji.enetitlement.infra.ddb.constants.MemeEmojiEntitlementDdbTokens;
import com.memecommerce.memeemoji.enetitlement.infra.ddb.schema.MemeEmojiEntitlementDdbSchema;
import com.memecommerce.memeemoji.enetitlement.infra.ddb.support.MemeEmojiEntitlementRepositorySupport;
import com.memecommerce.memeemoji.entitlement.domain.entity.MemeEmojiEntitlement;
import com.memecommerce.memeemoji.entitlement.domain.entity.MemeEmojiEntitlementStatus;
import com.memecommerce.memeemoji.entitlement.infra.validator.MemeEmojiEntitlementValidator;
import com.memecommerce.memeemoji.entitlement.snapshot.MemeEmojiEntitlementSnapshot;
import com.memecommerce.memeemoji.entitlement.usecase.query.GetMemeEmojiEntitlementSummaryPageQuery;
import com.memecommerce.platform.aws.ddb.codec.CursorCodec;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

public class MemeEmojiEntitlementQueryRepositoryV1 {
  private static final int MY_SUMMARY_PAGE_SIZE = 10;

  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final MemeEmojiEntitlementValidator validator;

  public MemeEmojiEntitlementQueryRepositoryV1(
      DynamoDbClient dynamoDbClient, String table, MemeEmojiEntitlementValidator validator) {
    this.dynamoDbClient =
        MemeEmojiEntitlementRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = MemeEmojiEntitlementRepositorySupport.requireTable(table);
    this.validator = validator;
  }

  public PageResult<MemeEmojiEntitlementSnapshot> getMySummaryPage(GetMemeEmojiEntitlementSummaryPageQuery query) {
    validator.validateGetMySummaryPage(query);

    Map<String, AttributeValue> exclusiveStartKey =
        query.getPageRequest() == null
            ? Map.of()
            : CursorCodec.decode(query.getPageRequest().getCursor());

    QueryResponse response = dynamoDbClient.query(
        buildGetMySummaryPageRequest(query, exclusiveStartKey));

    List<MemeEmojiEntitlementSnapshot> items = response.items().stream()
        .map(MemeEmojiEntitlementQueryRepositoryV1::toSnapshot)
        .toList();

    String nextCursor = CursorCodec.encode(response.lastEvaluatedKey());
    return PageResult.of(items, nextCursor, nextCursor != null);
  }

  private QueryRequest buildGetMySummaryPageRequest(
      GetMemeEmojiEntitlementSummaryPageQuery query,
      Map<String, AttributeValue> exclusiveStartKey) {
    QueryRequest.Builder builder = QueryRequest.builder()
        .tableName(table)
        .indexName(MemeEmojiEntitlementDdbSchema.INDEX_USER_SUB_STATUS_PURCHASED_AT)
        .keyConditionExpression(MemeEmojiEntitlementDdbExpressions.conditionUserSubStatusEquals())
        .expressionAttributeNames(expressionAttributeNames())
        .expressionAttributeValues(expressionAttributeValues(query))
        .scanIndexForward(false)
        .limit(MY_SUMMARY_PAGE_SIZE);

    if (exclusiveStartKey != null && !exclusiveStartKey.isEmpty()) {
      builder.exclusiveStartKey(exclusiveStartKey);
    }

    return builder.build();
  }

  private static Map<String, String> expressionAttributeNames() {
    return Map.of(
        MemeEmojiEntitlementDdbTokens.NAME_USER_SUB_STATUS,
        MemeEmojiEntitlementDdbSchema.FIELD_USER_SUB_STATUS);
  }

  private static Map<String, AttributeValue> expressionAttributeValues(
      GetMemeEmojiEntitlementSummaryPageQuery query) {
    return Map.of(
        MemeEmojiEntitlementDdbTokens.VALUE_USER_SUB_STATUS,
        AttributeValue.fromS(
            MemeEmojiEntitlement.userSubStatusOf(
                query.getUserSub(),
                MemeEmojiEntitlementStatus.OWNED)));
  }

  private static MemeEmojiEntitlementSnapshot toSnapshot(Map<String, AttributeValue> item) {
    return MemeEmojiEntitlementSnapshot.builder()
        .id(readS(item, MemeEmojiEntitlementDdbSchema.FIELD_ID))
        .userSub(readS(item, MemeEmojiEntitlementDdbSchema.FIELD_USER_SUB))
        .memeEmojiPackId(readS(item, MemeEmojiEntitlementDdbSchema.FIELD_MEME_EMOJI_PACK_ID))
        .orderId(readS(item, MemeEmojiEntitlementDdbSchema.FIELD_ORDER_ID))
        .paymentId(readS(item, MemeEmojiEntitlementDdbSchema.FIELD_PAYMENT_ID))
        .status(readS(item, MemeEmojiEntitlementDdbSchema.FIELD_STATUS))
        .purchasedAt(readS(item, MemeEmojiEntitlementDdbSchema.FIELD_PURCHASED_AT))
        .refundRequestedAt(readS(item, MemeEmojiEntitlementDdbSchema.FIELD_REFUND_REQUESTED_AT))
        .refundedAt(readS(item, MemeEmojiEntitlementDdbSchema.FIELD_REFUNDED_AT))
        .refundReason(readS(item, MemeEmojiEntitlementDdbSchema.FIELD_REFUND_REASON))
        .purchaseIdempotencyKey(
            readS(item, MemeEmojiEntitlementDdbSchema.FIELD_PURCHASE_IDEMPOTENCY_KEY))
        .refundIdempotencyKey(
            readS(item, MemeEmojiEntitlementDdbSchema.FIELD_REFUND_IDEMPOTENCY_KEY))
        .build();
  }


  private static String readS(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue value = item.get(fieldName);
    return value == null ? null : value.s();
  }
}

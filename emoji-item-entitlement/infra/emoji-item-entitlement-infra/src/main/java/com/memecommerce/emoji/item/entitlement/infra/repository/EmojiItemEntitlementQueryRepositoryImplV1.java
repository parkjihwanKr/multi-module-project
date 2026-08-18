package com.memecommerce.emoji.item.entitlement.infra.repository;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.item.entitlement.domain.entity.EmojiItemEntitlement;
import com.memecommerce.emoji.item.entitlement.domain.entity.EmojiItemEntitlementStatus;
import com.memecommerce.emoji.item.entitlement.domain.entity.EmojiItemEntitlementType;
import com.memecommerce.emoji.item.entitlement.infra.ddb.constants.EmojiItemEntitlementDdbExpressions;
import com.memecommerce.emoji.item.entitlement.infra.ddb.constants.EmojiItemEntitlementDdbTokens;
import com.memecommerce.emoji.item.entitlement.infra.ddb.schema.EmojiItemEntitlementDdbSchema;
import com.memecommerce.emoji.item.entitlement.infra.mapper.EmojiItemEntitlementItemMapper;
import com.memecommerce.emoji.item.entitlement.infra.support.EmojiItemEntitlementRepositorySupport;
import com.memecommerce.emoji.item.entitlement.port.usecase.query.EmojiItemEntitlementFilter;
import com.memecommerce.emoji.item.entitlement.port.usecase.query.GetEmojiItemEntitlementSummaryPageQuery;
import com.memecommerce.platform.aws.ddb.codec.CursorCodec;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

public class EmojiItemEntitlementQueryRepositoryImplV1 {
  private static final int DEFAULT_PAGE_SIZE = 10;

  private final DynamoDbClient dynamoDbClient;
  private final String table;

  public EmojiItemEntitlementQueryRepositoryImplV1(
      DynamoDbClient dynamoDbClient,
      String table) {
    this.dynamoDbClient =
        EmojiItemEntitlementRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = EmojiItemEntitlementRepositorySupport.requireTable(table);
  }

  public PageResult<EmojiItemEntitlement> getMySummaryPage(
      GetEmojiItemEntitlementSummaryPageQuery query) {
    validate(query);

    Map<String, AttributeValue> exclusiveStartKey =
        query.getPageRequest() == null
            ? Map.of()
            : CursorCodec.decode(query.getPageRequest().getCursor());

    QueryResponse response = dynamoDbClient.query(
        buildGetMySummaryPageRequest(query, exclusiveStartKey));

    List<EmojiItemEntitlement> items = response.items().stream()
        .map(EmojiItemEntitlementItemMapper::toDomain)
        .toList();

    String nextCursor = CursorCodec.encode(response.lastEvaluatedKey());
    return PageResult.of(items, nextCursor, nextCursor != null);
  }

  private QueryRequest buildGetMySummaryPageRequest(
      GetEmojiItemEntitlementSummaryPageQuery query,
      Map<String, AttributeValue> exclusiveStartKey) {
    QueryRequest.Builder builder = QueryRequest.builder()
        .tableName(table)
        .indexName(indexName(query.getType()))
        .keyConditionExpression(keyConditionExpression(query.getType()))
        .expressionAttributeNames(expressionAttributeNames(query.getType()))
        .expressionAttributeValues(expressionAttributeValues(query))
        .scanIndexForward(false)
        .limit(limit(query));

    if (exclusiveStartKey != null && !exclusiveStartKey.isEmpty()) {
      builder.exclusiveStartKey(exclusiveStartKey);
    }

    return builder.build();
  }

  private static void validate(GetEmojiItemEntitlementSummaryPageQuery query) {
    if (query == null) {
      throw new IllegalArgumentException("query는 필수입니다.");
    }
    if (query.getUserSub() == null || query.getUserSub().isBlank()) {
      throw new IllegalArgumentException("userSub는 필수입니다.");
    }
  }

  private static int limit(GetEmojiItemEntitlementSummaryPageQuery query) {
    if (query.getPageRequest() == null) {
      return DEFAULT_PAGE_SIZE;
    }
    return query.getPageRequest().clampSize(1, 100);
  }

  private static String indexName(EmojiItemEntitlementFilter filter) {
    return filter == EmojiItemEntitlementFilter.EMOJI_ITEM
        ? EmojiItemEntitlementDdbSchema.INDEX_USER_SUB_STATUS_PURCHASED_AT
        : EmojiItemEntitlementDdbSchema.INDEX_USER_SUB_STATUS_TYPE_PURCHASED_AT;
  }

  private static String keyConditionExpression(EmojiItemEntitlementFilter filter) {
    return filter == EmojiItemEntitlementFilter.EMOJI_ITEM
        ? EmojiItemEntitlementDdbExpressions.conditionUserSubStatusEquals()
        : EmojiItemEntitlementDdbExpressions.conditionUserSubStatusTypeEquals();
  }

  private static Map<String, String> expressionAttributeNames(EmojiItemEntitlementFilter filter) {
    if (filter == EmojiItemEntitlementFilter.EMOJI_ITEM) {
      return Map.of(
          EmojiItemEntitlementDdbTokens.NAME_USER_SUB_STATUS,
          EmojiItemEntitlementDdbSchema.FIELD_USER_SUB_STATUS);
    }

    return Map.of(
        EmojiItemEntitlementDdbTokens.NAME_USER_SUB_STATUS_TYPE,
        EmojiItemEntitlementDdbSchema.FIELD_USER_SUB_STATUS_TYPE);
  }

  private static Map<String, AttributeValue> expressionAttributeValues(
      GetEmojiItemEntitlementSummaryPageQuery query) {
    if (query.getType() == EmojiItemEntitlementFilter.EMOJI_ITEM) {
      return Map.of(
          EmojiItemEntitlementDdbTokens.VALUE_USER_SUB_STATUS,
          AttributeValue.fromS(
              EmojiItemEntitlement.userSubStatusOf(
                  query.getUserSub(),
                  EmojiItemEntitlementStatus.OWNED)));
    }

    return Map.of(
        EmojiItemEntitlementDdbTokens.VALUE_USER_SUB_STATUS_TYPE,
        AttributeValue.fromS(
            EmojiItemEntitlement.userSubStatusTypeOf(
                query.getUserSub(),
                EmojiItemEntitlementStatus.OWNED,
                itemType(query.getType()))));
  }

  private static EmojiItemEntitlementType itemType(EmojiItemEntitlementFilter filter) {
    return switch (filter) {
      case EMOJI -> EmojiItemEntitlementType.EMOJI;
      case MEME_EMOJI -> EmojiItemEntitlementType.MEME_EMOJI;
      case EMOJI_ITEM -> throw new IllegalArgumentException("EMOJI_ITEM은 itemType으로 변환할 수 없습니다.");
    };
  }
}

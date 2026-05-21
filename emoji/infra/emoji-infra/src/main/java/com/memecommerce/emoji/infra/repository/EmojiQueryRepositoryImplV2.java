package com.memecommerce.emoji.infra.repository;

import static com.memecommerce.emoji.infra.constants.EmojiConstants.CREATED_AT;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.DESCRIPTION;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.ID;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.IS_DELETED;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.NAME;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.OWNER_SUB;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.PRIMARY_IMAGE_KEY;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.STATUS;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.INDEX_ALL_BY_CREATED_AT;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.INDEX_OWNER_BY_CREATED_AT;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.KEY_ALL;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.KEY_OWNER_PREFIX;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.NAME_CREATED_AT;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.NAME_DESCRIPTION;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.NAME_GSI1_PK;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.NAME_GSI2_PK;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.NAME_ID;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.NAME_IS_DELETED;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.NAME_NAME;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.NAME_OWNER_SUB;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.NAME_PRIMARY_IMAGE_KEY;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.NAME_STATUS;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.PROJECTION_SUMMARY;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.VALUE_GSI1_PK;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.VALUE_GSI2_PK;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.VALUE_IS_DELETED;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.VALUE_STATUS;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.infra.codec.EmojiCursorCodec;
import com.memecommerce.emoji.infra.mapper.EmojiItemMapper;
import com.memecommerce.emoji.infra.mapper.GetEmojiItemMapper;
import com.memecommerce.emoji.infra.validator.EmojiValidator;
import com.memecommerce.emoji.port.repository.EmojiQueryRepositoryV2;
import com.memecommerce.emoji.port.usecase.query.GetEmojiSummaryQuery;
import com.memecommerce.emoji.port.usecase.result.GetSummarizedEmojiResult;
import com.memecommerce.emoji.port.usecase.sort.EmojiSortType;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.BatchGetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.BatchGetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.KeysAndAttributes;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

public class EmojiQueryRepositoryImplV2 implements EmojiQueryRepositoryV2 {
  private final String emojiTable;
  private final DynamoDbClient dynamoDbClient;
  private final EmojiCursorCodec emojiCursorCodec;
  private final EmojiValidator emojiValidator;

  public EmojiQueryRepositoryImplV2(
      String emojiTable,
      DynamoDbClient dynamoDbClient,
      EmojiCursorCodec emojiCursorCodec,
      EmojiValidator emojiValidator) {
    this.emojiTable = EmojiRepositorySupport.requireTable(emojiTable);
    this.dynamoDbClient = EmojiRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.emojiCursorCodec = EmojiRepositorySupport.requireEmojiCursorCodec(emojiCursorCodec);
    this.emojiValidator = EmojiRepositorySupport.requireEmojiValidator(emojiValidator);
  }

  @Override
  public Optional<EmojiPack> findById(String id) {
    emojiValidator.validateId(id);

    Map<String, AttributeValue> key = Map.of(
        ID, AttributeValue.builder().s(id).build());

    GetItemResponse response = dynamoDbClient.getItem(
        GetItemRequest.builder()
            .tableName(emojiTable)
            .key(key)
            .build());

    if (response.item() == null || response.item().isEmpty())
      return Optional.empty();

    return Optional.of(EmojiItemMapper.toDomain(response.item()));
  }

  @Override
  public Map<String, EmojiPack> findByIds(Set<String> ids) {
    emojiValidator.validateFindByIds(ids);
    if (ids == null || ids.isEmpty()) return Map.of();

    Map<String, EmojiPack> result = new HashMap<>();
    List<Map<String, AttributeValue>> keys = ids.stream()
        .filter(id -> id != null && !id.isBlank())
        .map(id -> Map.of(ID, AttributeValue.builder().s(id).build()))
        .toList();

    for (int offset = 0; offset < keys.size(); offset += 100) {
      List<Map<String, AttributeValue>> chunk =
          keys.subList(offset, Math.min(offset + 100, keys.size()));
      batchGet(chunk).forEach(emoji -> result.put(emoji.getId(), emoji));
    }

    return result;
  }

  private List<EmojiPack> batchGet(List<Map<String, AttributeValue>> keys) {
    if (keys == null || keys.isEmpty()) return List.of();

    Map<String, KeysAndAttributes> requestItems =
        Map.of(emojiTable, KeysAndAttributes.builder().keys(keys).build());
    BatchGetItemResponse response;
    List<EmojiPack> result = new java.util.ArrayList<>();

    do {
      response = dynamoDbClient.batchGetItem(
          BatchGetItemRequest.builder().requestItems(requestItems).build());
      response.responses().getOrDefault(emojiTable, List.of()).stream()
          .map(EmojiItemMapper::toDomain)
          .forEach(result::add);
      requestItems = response.unprocessedKeys();
    } while (requestItems != null && !requestItems.isEmpty());

    return result;
  }

  @Override
  public PageResult<GetSummarizedEmojiResult> getSummaryPage(GetEmojiSummaryQuery query) {
    emojiValidator.validateGetSummaries(query);

    QueryPlan plan = resolvePlan(query);

    QueryRequest.Builder builder = QueryRequest.builder()
        .tableName(emojiTable)
        .indexName(plan.indexName())
        .keyConditionExpression(plan.keyConditionExpression())
        .expressionAttributeNames(createExpressionAttributeNames())
        .expressionAttributeValues(plan.expressionAttributeValues())
        .projectionExpression(PROJECTION_SUMMARY)
        .scanIndexForward(plan.scanIndexForward())
        .limit(query.getSize());

    if (plan.filterExpression() != null && !plan.filterExpression().isBlank()) {
      builder.filterExpression(plan.filterExpression());
    }

    Map<String, AttributeValue> exclusiveStartKey = emojiCursorCodec.decode(query.getCursor());
    if (exclusiveStartKey != null && !exclusiveStartKey.isEmpty()) {
      builder.exclusiveStartKey(exclusiveStartKey);
    }

    QueryResponse response = dynamoDbClient.query(builder.build());

    List<GetSummarizedEmojiResult> items = response.items().stream()
        .map(GetEmojiItemMapper::toGetSummarizedEmojiResult)
        .toList();

    String nextCursor = emojiCursorCodec.encode(response.lastEvaluatedKey());

    return PageResult.<GetSummarizedEmojiResult>builder()
        .items(items)
        .nextCursor(nextCursor)
        .hasMore(nextCursor != null)
        .build();
  }

  private QueryPlan resolvePlan(GetEmojiSummaryQuery query) {
    boolean ownerOnly = Boolean.TRUE.equals(query.isMine());
    boolean activeOnly = isActiveOnly(query);
    boolean latestFirst = isLatestFirst(query);

    if (ownerOnly && activeOnly) {
      Map<String, AttributeValue> values = new HashMap<>();
      values.put(VALUE_GSI2_PK, AttributeValue.builder()
          .s(KEY_OWNER_PREFIX + query.getOwnerSub())
          .build());
      values.put(VALUE_STATUS, AttributeValue.builder()
          .s(query.getStatus().getCode())
          .build());
      values.put(VALUE_IS_DELETED, AttributeValue.builder()
          .bool(false)
          .build());

      return new QueryPlan(
          INDEX_OWNER_BY_CREATED_AT,
          NAME_GSI2_PK + " = " + VALUE_GSI2_PK,
          NAME_STATUS + " = " + VALUE_STATUS + " AND " + NAME_IS_DELETED + " = " + VALUE_IS_DELETED,
          values,
          !latestFirst
      );
    }

    if (ownerOnly) {
      Map<String, AttributeValue> values = new HashMap<>();
      values.put(VALUE_GSI2_PK, AttributeValue.builder()
          .s(KEY_OWNER_PREFIX + query.getOwnerSub())
          .build());
      values.put(VALUE_IS_DELETED, AttributeValue.builder()
          .bool(false)
          .build());

      return new QueryPlan(
          INDEX_OWNER_BY_CREATED_AT,
          NAME_GSI2_PK + " = " + VALUE_GSI2_PK,
          NAME_IS_DELETED + " = " + VALUE_IS_DELETED,
          values,
          !latestFirst
      );
    }

    if (activeOnly) {
      Map<String, AttributeValue> values = new HashMap<>();
      values.put(VALUE_GSI1_PK, AttributeValue.builder()
          .s(KEY_ALL)
          .build());
      values.put(VALUE_STATUS, AttributeValue.builder()
          .s(query.getStatus().getCode())
          .build());
      values.put(VALUE_IS_DELETED, AttributeValue.builder()
          .bool(false)
          .build());

      return new QueryPlan(
          INDEX_ALL_BY_CREATED_AT,
          NAME_GSI1_PK + " = " + VALUE_GSI1_PK,
          NAME_STATUS + " = " + VALUE_STATUS + " AND " + NAME_IS_DELETED + " = " + VALUE_IS_DELETED,
          values,
          !latestFirst
      );
    }

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(VALUE_GSI1_PK, AttributeValue.builder()
        .s(KEY_ALL)
        .build());
    values.put(VALUE_IS_DELETED, AttributeValue.builder()
        .bool(false)
        .build());

    return new QueryPlan(
        INDEX_ALL_BY_CREATED_AT,
        NAME_GSI1_PK + " = " + VALUE_GSI1_PK,
        NAME_IS_DELETED + " = " + VALUE_IS_DELETED,
        values,
        !latestFirst
    );
  }

  private Map<String, String> createExpressionAttributeNames() {
    Map<String, String> names = new HashMap<>();
    names.put(NAME_GSI1_PK, "gsi1Pk");
    names.put(NAME_GSI2_PK, "gsi2Pk");
    names.put(NAME_STATUS, STATUS);
    names.put(NAME_ID, ID);
    names.put(NAME_NAME, NAME);
    names.put(NAME_DESCRIPTION, DESCRIPTION);
    names.put(NAME_OWNER_SUB, OWNER_SUB);
    names.put(NAME_PRIMARY_IMAGE_KEY, PRIMARY_IMAGE_KEY);
    names.put(NAME_CREATED_AT, CREATED_AT);
    names.put(NAME_IS_DELETED, IS_DELETED);
    return names;
  }

  private boolean isActiveOnly(GetEmojiSummaryQuery query) {
    return query.getStatus() != null;
  }

  private boolean isLatestFirst(GetEmojiSummaryQuery query) {
    if (query.getSort() == null) return true;

    return !EmojiSortType.OLDEST.equals(query.getSort());
  }

  private record QueryPlan(
      String indexName,
      String keyConditionExpression,
      String filterExpression,
      Map<String, AttributeValue> expressionAttributeValues,
      boolean scanIndexForward
  ) {
  }
}

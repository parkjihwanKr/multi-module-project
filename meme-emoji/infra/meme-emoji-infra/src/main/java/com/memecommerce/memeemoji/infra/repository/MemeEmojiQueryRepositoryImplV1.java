package com.memecommerce.memeemoji.infra.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.memeemoji.contract.sort.MemeEmojiSortType;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.infra.ddb.constants.MemeEmojiDdbExpressions;
import com.memecommerce.memeemoji.infra.ddb.mapper.MemeEmojiRecordMapper;
import com.memecommerce.memeemoji.infra.ddb.schema.MemeEmojiDdbSchema;
import com.memecommerce.memeemoji.infra.ddb.support.MemeEmojiRepositorySupport;
import com.memecommerce.memeemoji.infra.mapper.MemeEmojiSummaryQueryMapper;
import com.memecommerce.memeemoji.infra.validator.MemeEmojiValidator;
import com.memecommerce.memeemoji.port.repository.MemeEmojiQueryRepositoryV1;
import com.memecommerce.memeemoji.port.usecase.query.GetSummarizedMemeEmojiQuery;
import com.memecommerce.memeemoji.port.usecase.result.GetSummarizedMemeEmojiResult;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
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
import software.amazon.awssdk.services.dynamodb.model.Select;

public class MemeEmojiQueryRepositoryImplV1 implements MemeEmojiQueryRepositoryV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final ObjectMapper objectMapper;
  private final MemeEmojiValidator validator;

  public MemeEmojiQueryRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String table,
      ObjectMapper objectMapper, MemeEmojiValidator validator) {
    this.dynamoDbClient = MemeEmojiRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = MemeEmojiRepositorySupport.requireTable(table);
    this.objectMapper = objectMapper;
    this.validator = validator;
  }

  @Override
  public Optional<MemeEmojiPack> findById(String id) {
    // 1) ID
    validator.validateId(id);

    // 2) PK key
    Map<String, AttributeValue> key =
        Map.of(MemeEmojiDdbSchema.FIELD_ID, AttributeValue.builder().s(id).build());

    // 3) GetItemRequest 조립
    GetItemRequest request =
        GetItemRequest.builder()
            .tableName(table)
            .key(key)
            // 승인·반려는 바로 직전 심사자의 상태와 버전을 조건식에 사용하므로 stale read를 허용하지 않는다.
            .consistentRead(true)
            .build();

    GetItemResponse response = dynamoDbClient.getItem(request);
    if (!response.hasItem() || response.item().isEmpty())
      return Optional.empty();

    // 4) Optional 응답
    return Optional.of(MemeEmojiRecordMapper.toDomain(response.item()));
  }

  @Override
  public Map<String, MemeEmojiPack> findByIds(Set<String> ids) {
    if (ids == null || ids.isEmpty()) return Map.of();

    Map<String, MemeEmojiPack> result = new HashMap<>();
    List<Map<String, AttributeValue>> keys = ids.stream()
        .filter(id -> id != null && !id.isBlank())
        .map(id -> Map.of(
            MemeEmojiDdbSchema.FIELD_ID,
            AttributeValue.builder().s(id).build()))
        .toList();

    for (int offset = 0; offset < keys.size(); offset += 100) {
      List<Map<String, AttributeValue>> chunk =
          keys.subList(offset, Math.min(offset + 100, keys.size()));
      batchGet(chunk).forEach(memeEmoji -> result.put(memeEmoji.getId(), memeEmoji));
    }

    return result;
  }

  private List<MemeEmojiPack> batchGet(List<Map<String, AttributeValue>> keys) {
    if (keys == null || keys.isEmpty()) return List.of();

    Map<String, KeysAndAttributes> requestItems =
        Map.of(table, KeysAndAttributes.builder().keys(keys).build());
    BatchGetItemResponse response;
    List<MemeEmojiPack> result = new ArrayList<>();

    do {
      response = dynamoDbClient.batchGetItem(
          BatchGetItemRequest.builder().requestItems(requestItems).build());
      response.responses().getOrDefault(table, List.of()).stream()
          .map(MemeEmojiRecordMapper::toDomain)
          .forEach(result::add);
      requestItems = response.unprocessedKeys();
    } while (requestItems != null && !requestItems.isEmpty());

    return result;
  }

  @Override
  public PageResult<GetSummarizedMemeEmojiResult> getSummaries(
      GetSummarizedMemeEmojiQuery query) {

    PageRequest pageRequest = query.getPageRequest();
    int size = pageRequest.clampSize(1, 100);
    boolean scanIndexForward = MemeEmojiSortType.OLDEST.equals(query.getSort());

    QueryRequest.Builder builder =
        QueryRequest.builder()
            .tableName(table)
            .projectionExpression(MemeEmojiDdbExpressions.projectionSummary())
            .expressionAttributeNames(MemeEmojiSummaryQueryMapper.expressionAttributeNames(query))
            .scanIndexForward(scanIndexForward)
            .limit(size);

    if (query.isMine()) {
      validator.validateOwnerSub(query.getOwnerSub());

      builder.indexName(MemeEmojiDdbSchema.OWNER_SUB_CREATED_AT_INDEX)
          .keyConditionExpression(MemeEmojiDdbExpressions.keyConditionOwnerSub())
          .expressionAttributeValues(MemeEmojiSummaryQueryMapper.buildMineValues(query))
          .filterExpression(MemeEmojiSummaryQueryMapper.buildMineFilterExpression(query));
    } else {
      if (query.getReviewStage() != null) {
        builder.indexName(MemeEmojiDdbSchema.REVIEW_STAGE_CREATED_AT_INDEX)
            .keyConditionExpression(MemeEmojiDdbExpressions.keyConditionReviewStage())
            .expressionAttributeNames(MemeEmojiDdbExpressions.namesForReviewStageSummary())
            .expressionAttributeValues(
                MemeEmojiSummaryQueryMapper.buildReviewStageValues(query.getReviewStage()))
            .filterExpression(MemeEmojiSummaryQueryMapper.buildPublicFilterExpression());
      } else if (query.getFinalStage() != null) {
        builder.indexName(MemeEmojiDdbSchema.FINAL_STAGE_CREATED_AT_INDEX)
            .keyConditionExpression(MemeEmojiDdbExpressions.keyConditionFinalStage())
            .expressionAttributeNames(MemeEmojiDdbExpressions.namesForFinalStageSummary())
            .expressionAttributeValues(
                MemeEmojiSummaryQueryMapper.buildFinalStageValues(query.getFinalStage()))
            .filterExpression(MemeEmojiSummaryQueryMapper.buildPublicFilterExpression());
      } else {
        MemeEmojiPackStatus status =
            query.getStatus() == null ? MemeEmojiPackStatus.ACTIVE : query.getStatus();

        builder.indexName(MemeEmojiDdbSchema.STATUS_CREATED_AT_INDEX)
            .keyConditionExpression(MemeEmojiDdbExpressions.keyConditionStatus())
            .expressionAttributeValues(MemeEmojiSummaryQueryMapper.buildPublicValues(status))
            .filterExpression(MemeEmojiSummaryQueryMapper.buildPublicFilterExpression());
      }
    }

    Map<String, AttributeValue> exclusiveStartKey = decodeCursor(pageRequest.getCursor());
    if (!exclusiveStartKey.isEmpty()) {
      builder.exclusiveStartKey(exclusiveStartKey);
    }

    QueryResponse response = dynamoDbClient.query(builder.build());

    List<GetSummarizedMemeEmojiResult> items = response.items().stream()
        .map(MemeEmojiRecordMapper::toDomain)
        .map(GetSummarizedMemeEmojiResult::from)
        .toList();

    String nextCursor =
        response.lastEvaluatedKey() == null || response.lastEvaluatedKey().isEmpty()
            ? null
            : encodeCursor(response.lastEvaluatedKey());

    return PageResult.of(items, nextCursor);
  }

  @Override
  public int getMyMemeEmojiTotalCount(String ownerSub) {
    validator.validateOwnerSub(ownerSub);

    Map<String, AttributeValue> values = Map.of(
        MemeEmojiDdbExpressions.valueOwnerSub(),
        AttributeValue.builder().s(ownerSub).build(),
        MemeEmojiDdbExpressions.valueIsDeleted(),
        AttributeValue.builder().bool(false).build());

    Map<String, AttributeValue> exclusiveStartKey = Map.of();
    int totalCount = 0;

    do {
      QueryRequest.Builder builder = QueryRequest.builder()
          .tableName(table)
          .indexName(MemeEmojiDdbSchema.OWNER_SUB_CREATED_AT_INDEX)
          .keyConditionExpression(MemeEmojiDdbExpressions.keyConditionOwnerSub())
          .filterExpression(MemeEmojiDdbExpressions.filterIsNotDeleted())
          .expressionAttributeNames(MemeEmojiDdbExpressions.namesForOwnerCount())
          .expressionAttributeValues(values)
          .select(Select.COUNT);

      if (!exclusiveStartKey.isEmpty()) {
        builder.exclusiveStartKey(exclusiveStartKey);
      }

      QueryResponse response = dynamoDbClient.query(builder.build());
      totalCount += response.count();
      exclusiveStartKey = response.lastEvaluatedKey() == null
          ? Map.of()
          : response.lastEvaluatedKey();
    } while (!exclusiveStartKey.isEmpty());

    return totalCount;
  }

  private String encodeCursor(Map<String, AttributeValue> lastEvaluatedKey) {
    try {
      String json = objectMapper.writeValueAsString(lastEvaluatedKey);
      return Base64.getUrlEncoder()
          .withoutPadding()
          .encodeToString(json.getBytes(StandardCharsets.UTF_8));
    } catch (JsonProcessingException e) {
      throw new IllegalStateException("Failed to encode cursor", e);
    }
  }

  private Map<String, AttributeValue> decodeCursor(String cursor) {
    if (cursor == null || cursor.isBlank()) {
      return Map.of();
    }

    try {
      byte[] decoded = Base64.getUrlDecoder().decode(cursor);
      String json = new String(decoded, StandardCharsets.UTF_8);
      return objectMapper.readValue(
          json,
          new TypeReference<Map<String, AttributeValue>>() {});
    } catch (Exception e) {
      throw new IllegalArgumentException("Invalid cursor", e);
    }
  }
}

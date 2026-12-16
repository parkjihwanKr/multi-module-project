package com.memecommerce.memeemoji.infra.export.repository;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.infra.ddb.constants.MemeEmojiDdbExpressions;
import com.memecommerce.memeemoji.infra.ddb.mapper.MemeEmojiRecordMapper;
import com.memecommerce.memeemoji.infra.ddb.schema.MemeEmojiDdbSchema;
import com.memecommerce.memeemoji.infra.ddb.support.MemeEmojiRepositorySupport;
import com.memecommerce.memeemoji.infra.export.validator.MemeEmojiOutboundValidator;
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

public class MemeEmojiQueryOutboundDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final MemeEmojiOutboundValidator validator;

  public MemeEmojiQueryOutboundDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String table,
      MemeEmojiOutboundValidator validator) {
    this.dynamoDbClient = MemeEmojiRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = MemeEmojiRepositorySupport.requireTable(table);
    this.validator = validator;
  }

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
            .build();

    GetItemResponse response = dynamoDbClient.getItem(request);
    if (!response.hasItem() || response.item().isEmpty())
      return Optional.empty();

    // 4) Optional 응답
    return Optional.of(MemeEmojiRecordMapper.toDomain(response.item()));
  }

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
}

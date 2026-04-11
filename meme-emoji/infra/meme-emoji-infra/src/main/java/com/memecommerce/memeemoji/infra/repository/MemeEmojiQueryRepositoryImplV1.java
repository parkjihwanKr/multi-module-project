package com.memecommerce.memeemoji.infra.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants;
import com.memecommerce.memeemoji.infra.mapper.MemeEmojiRecordMapper;
import com.memecommerce.memeemoji.infra.mapper.MemeEmojiSummaryQueryMapper;
import com.memecommerce.memeemoji.infra.validator.MemeEmojiValidator;
import com.memecommerce.memeemoji.repository.MemeEmojiQueryRepositoryV1;
import com.memecommerce.memeemoji.usecase.query.GetSummarizedMemeEmojiQuery;
import com.memecommerce.memeemoji.usecase.result.GetSummarizedMemeEmojiResult;
import com.memecommerce.memeemoji.usecase.sort.MemeEmojiSortType;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

@RequiredArgsConstructor
public class MemeEmojiQueryRepositoryImplV1 implements MemeEmojiQueryRepositoryV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final ObjectMapper objectMapper;
  private final MemeEmojiValidator validator;

  @Override
  public Optional<MemeEmoji> findById(String id) {
    // 1) ID 검증
    validator.validateId(id);

    // 2) PK key 생성
    Map<String, AttributeValue> key =
        Map.of(MemeEmojiDdbConstants.FIELD_ID, AttributeValue.builder().s(id).build());

    // 3) 단건 조회
    GetItemRequest request =
        GetItemRequest.builder()
            .tableName(table)
            .key(key)
            .build();

    GetItemResponse response = dynamoDbClient.getItem(request);
    if (!response.hasItem() || response.item().isEmpty()) {
      return Optional.empty();
    }

    // 4) Domain 변환
    return Optional.of(MemeEmojiRecordMapper.toDomain(response.item()));
  }

  @Override
  public PageResult<GetSummarizedMemeEmojiResult> getSummaries(
      GetSummarizedMemeEmojiQuery query) {

    // 1) page/sort 계산
    PageRequest pageRequest = query.getPageRequest();
    int size = pageRequest.clampSize(1, 100);
    boolean scanIndexForward = MemeEmojiSortType.OLDEST.equals(query.getSort());

    // 2) mine 여부에 따라 index/query 구성
    QueryRequest.Builder builder =
        QueryRequest.builder()
            .tableName(table)
            .projectionExpression(MemeEmojiDdbConstants.PROJECTION_SUMMARY)
            .expressionAttributeNames(MemeEmojiSummaryQueryMapper.expressionAttributeNames())
            .scanIndexForward(scanIndexForward)
            .limit(size);

    if (query.isMine()) {
      validator.validateOwnerSub(query.getOwnerSub());

      builder.indexName(MemeEmoji.OWNER_SUB_CREATED_AT_INDEX)
          .keyConditionExpression(
              MemeEmojiDdbConstants.NAME_OWNER_SUB
                  + " = "
                  + MemeEmojiDdbConstants.VALUE_OWNER_SUB)
          .expressionAttributeValues(MemeEmojiSummaryQueryMapper.buildMineValues(query))
          .filterExpression(MemeEmojiSummaryQueryMapper.buildMineFilterExpression(query));
    } else {
      MemeEmojiStatus status =
          query.getStatus() == null ? MemeEmojiStatus.ACTIVE : query.getStatus();

      builder.indexName(MemeEmoji.STATUS_CREATED_AT_INDEX)
          .keyConditionExpression(
              MemeEmojiDdbConstants.NAME_STATUS
                  + " = "
                  + MemeEmojiDdbConstants.VALUE_STATUS)
          .expressionAttributeValues(MemeEmojiSummaryQueryMapper.buildPublicValues(status))
          .filterExpression(MemeEmojiSummaryQueryMapper.buildPublicFilterExpression());
    }

    // 3) cursor 적용
    Map<String, AttributeValue> exclusiveStartKey = decodeCursor(pageRequest.getCursor());
    if (!exclusiveStartKey.isEmpty()) {
      builder.exclusiveStartKey(exclusiveStartKey);
    }

    // 4) query 실행
    QueryResponse response = dynamoDbClient.query(builder.build());

    // 5) item -> result 변환
    List<GetSummarizedMemeEmojiResult> items = response.items().stream()
        .map(MemeEmojiRecordMapper::toDomain)
        .map(GetSummarizedMemeEmojiResult::from)
        .toList();

    // 6) next cursor 계산
    String nextCursor =
        response.lastEvaluatedKey() == null || response.lastEvaluatedKey().isEmpty()
            ? null
            : encodeCursor(response.lastEvaluatedKey());

    // 7) page 반환
    return PageResult.of(items, nextCursor);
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

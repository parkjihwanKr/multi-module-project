package com.memecommerce.meme.infra.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.meme.domain.entity.Meme;
import com.memecommerce.meme.domain.exception.MemeCustomException;
import com.memecommerce.meme.domain.exception.MemeExceptionCode;
import com.memecommerce.meme.infra.constants.MemeConstants;
import com.memecommerce.meme.infra.constants.MemeDdbConstants;
import com.memecommerce.meme.infra.mapper.MemeRecordMapper;
import com.memecommerce.meme.infra.validator.MemeValidator;
import com.memecommerce.meme.port.repository.MemeQueryRepositoryV1;
import com.memecommerce.meme.port.usecase.query.GetMemeListQuery;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

@RequiredArgsConstructor
public class MemeQueryRepositoryImplV1 implements MemeQueryRepositoryV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String tableName;
  private final ObjectMapper objectMapper;
  private final MemeValidator memeValidator;

  @Override
  public Optional<Meme> findById(String id) {
    // 1) ID 검증
    memeValidator.validateId(id);

    // 2) PK Key 생성
    Map<String, AttributeValue> key =
        Map.of(MemeConstants.FIELD_ID, AttributeValue.builder().s(id).build());

    // 3) 단건 조회
    GetItemRequest request =
        GetItemRequest.builder()
            .tableName(tableName)
            .key(key)
            .build();

    GetItemResponse response = dynamoDbClient.getItem(request);
    if (!response.hasItem() || response.item().isEmpty()) {
      return Optional.empty();
    }

    // 4) Meme 변환 후 반환
    return Optional.of(MemeRecordMapper.toMeme(response.item()));
  }

  @Override
  public PageResult<Meme> findList(GetMemeListQuery query) {
    // 1) 페이지 요청 계산
    PageRequest pageRequest = query.getPageRequest();
    int size = pageRequest.clampSize(1, 100);

    // 2) 정렬 방향 계산
    boolean scanIndexForward =
        switch (query.getOrder()) {
          case LATEST -> false;
          case OLDEST -> true;
        };

    // 3) GSI 조회 요청 생성
    QueryRequest.Builder requestBuilder =
        QueryRequest.builder()
            .tableName(tableName)
            .indexName(MemeConstants.GSI_STATUS_UPDATED_AT)
            .keyConditionExpression(MemeDdbConstants.EXPR_KEY_CONDITION_STATUS)
            .expressionAttributeNames(
                Map.of(
                    MemeDdbConstants.EXPR_STATUS, MemeConstants.FIELD_STATUS))
            .expressionAttributeValues(
                Map.of(
                    MemeDdbConstants.EXPR_VALUE_STATUS, AttributeValue.builder().s(query.getStatus()).build()))
            .scanIndexForward(scanIndexForward)
            .limit(size);

    // 4) 커서 적용
    Map<String, AttributeValue> exclusiveStartKey = decodeCursor(pageRequest.getCursor());
    if (!exclusiveStartKey.isEmpty()) {
      requestBuilder.exclusiveStartKey(exclusiveStartKey);
    }

    // 5) 조회 실행
    QueryResponse response = dynamoDbClient.query(requestBuilder.build());

    // 6) 결과 변환
    List<Meme> memes =
        response.items().stream()
            .map(MemeRecordMapper::toMeme)
            .collect(Collectors.toList());

    // 7) 다음 커서 계산
    String nextCursor =
        response.lastEvaluatedKey() != null && !response.lastEvaluatedKey().isEmpty()
            ? encodeCursor(response.lastEvaluatedKey())
            : null;

    // 8) 페이지 결과 반환
    return PageResult.of(memes, nextCursor);
  }

  @Override
  public void assertNameNotDuplicated(String name) {
    // 1) 이름 검증
    memeValidator.validateName(name);

    // 2) 이름 GSI에서 동일 이름 존재 여부를 조회
    QueryResponse response = dynamoDbClient.query(
        QueryRequest.builder()
            .tableName(tableName)
            .indexName(MemeConstants.GSI_NAME)
            .keyConditionExpression(MemeDdbConstants.EXPR_NAME_NAME + " = "
                + MemeDdbConstants.EXPR_VALUE_NAME)
            .expressionAttributeNames(Map.of(
                MemeDdbConstants.EXPR_NAME_NAME, MemeDdbConstants.ATTR_NAME))
            .expressionAttributeValues(Map.of(
                MemeDdbConstants.EXPR_VALUE_NAME, AttributeValue.builder().s(name).build()))
            .limit(1)
            .build());
    if (response.count() > 0) {
      throw new MemeCustomException(MemeExceptionCode.CONFLICT, "이미 사용 중인 밈 이름입니다.");
    }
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

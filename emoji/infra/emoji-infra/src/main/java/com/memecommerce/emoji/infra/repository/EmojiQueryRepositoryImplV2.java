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
import com.memecommerce.emoji.infra.mapper.GetEmojiItemMapper;
import com.memecommerce.emoji.port.repository.EmojiQueryRepositoryV2;
import com.memecommerce.emoji.port.usecase.query.GetSummarizedEmojiQuery;
import com.memecommerce.emoji.port.usecase.result.GetSummarizedEmojiResult;
import com.memecommerce.emoji.port.usecase.sort.EmojiSortType;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.BatchGetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.BatchGetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.KeysAndAttributes;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

/**
 * 1) Emoji 목록 조회용 low-level QueryRepository 구현
 * 2) GSI 기반 정렬/필터 조회를 담당
 * 3) cursor는 이전 조회의 LastEvaluatedKey를 직렬화한 값
 * 4) 다음 요청에서 cursor를 decode하여 ExclusiveStartKey로 복원
 * 5) 즉, cursor는 DynamoDB 페이지네이션의 시작 지점을 이어주는 역할
 */
@RequiredArgsConstructor
public class EmojiQueryRepositoryImplV2 implements EmojiQueryRepositoryV2 {
  private final String emojiTable;
  private final DynamoDbClient dynamoDbClient;
  private final EmojiCursorCodec emojiCursorCodec;

  @Override
  public Optional<EmojiPack> findById(String id) {
    // 1) 기본 키 구성
    Map<String, AttributeValue> key = Map.of(
        ID, AttributeValue.builder().s(id).build());

    // 2) GetItem 실행
    GetItemResponse response = dynamoDbClient.getItem(
        GetItemRequest.builder()
            .tableName(emojiTable)
            .key(key)
            .build());

    // 3) item 없으면 empty 반환
    if (response.item() == null || response.item().isEmpty())
      return Optional.empty();

    // 4) item -> Emoji 변환
    return Optional.of(GetEmojiItemMapper.toEmoji(response.item()));
  }

  @Override
  public Map<String, EmojiPack> findByIds(Set<String> ids) {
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
          .map(GetEmojiItemMapper::toEmoji)
          .forEach(result::add);
      requestItems = response.unprocessedKeys();
    } while (requestItems != null && !requestItems.isEmpty());

    return result;
  }

  @Override
  public PageResult<GetSummarizedEmojiResult> getSummaries(GetSummarizedEmojiQuery query) {
    // 1) 조회 전략 결정
    QueryPlan plan = resolvePlan(query);

    // 2) QueryRequest 생성
    QueryRequest.Builder builder = QueryRequest.builder()
        .tableName(emojiTable)
        .indexName(plan.indexName())
        .keyConditionExpression(plan.keyConditionExpression())
        .expressionAttributeNames(createExpressionAttributeNames())
        .expressionAttributeValues(plan.expressionAttributeValues())
        .projectionExpression(PROJECTION_SUMMARY)
        .scanIndexForward(plan.scanIndexForward())
        .limit(query.getSize());

    // 3) filter expression 적용
    if (plan.filterExpression() != null && !plan.filterExpression().isBlank()) {
      builder.filterExpression(plan.filterExpression());
    }

    // 4) cursor -> exclusiveStartKey 복원
    Map<String, AttributeValue> exclusiveStartKey = emojiCursorCodec.decode(query.getCursor());
    if (exclusiveStartKey != null && !exclusiveStartKey.isEmpty()) {
      builder.exclusiveStartKey(exclusiveStartKey);
    }

    // 5) DynamoDB query 실행
    QueryResponse response = dynamoDbClient.query(builder.build());

    // 6) projection 결과 변환
    List<GetSummarizedEmojiResult> items = response.items().stream()
        .map(GetEmojiItemMapper::toGetSummarizedEmojiResult)
        .toList();

    // 7) lastEvaluatedKey -> nextCursor 변환
    String nextCursor = emojiCursorCodec.encode(response.lastEvaluatedKey());

    // 8) 페이지 결과 반환
    return PageResult.<GetSummarizedEmojiResult>builder()
        .items(items)
        .nextCursor(nextCursor)
        .hasMore(nextCursor != null)
        .build();
  }

  private QueryPlan resolvePlan(GetSummarizedEmojiQuery query) {
    // 1) 요청 조건 해석
    boolean ownerOnly = Boolean.TRUE.equals(query.isMine());
    boolean activeOnly = isActiveOnly(query);
    boolean latestFirst = isLatestFirst(query);

    // 2) 내 이모지 + 상태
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

    // 3) 내 이모지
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

    // 4) 전체 + 상태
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

    // 5) 전체 기본 조회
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
    // 1) alias 매핑 생성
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

  private boolean isActiveOnly(GetSummarizedEmojiQuery query) {
    // 1) 상태 조건 존재 여부 확인
    return query.getStatus() != null;
  }

  private boolean isLatestFirst(GetSummarizedEmojiQuery query) {
    // 1) 기본 정렬은 최신순
    if (query.getSort() == null) {
      return true;
    }

    // 2) oldest면 오래된순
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

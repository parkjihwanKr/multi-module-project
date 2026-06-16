package com.memecommerce.emoji.infra.repository;

import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.INDEX_ALL_BY_CREATED_AT;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.INDEX_OWNER_BY_CREATED_AT;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.NAME_CREATED_AT;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.NAME_DESCRIPTION;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.NAME_EMOJI_IMAGE_REFS;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.NAME_ID;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.NAME_IS_DELETED;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.NAME_NAME;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.NAME_OWNER_SUB;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.NAME_PRIMARY_IMAGE_KEY;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.NAME_STATUS;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.NAME_UPDATED_AT;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.NAME_VER;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.PROJECTION_SUMMARY;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.VALUE_IS_DELETED;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.VALUE_OWNER_SUB;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.VALUE_STATUS;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.infra.codec.EmojiCursorCodec;
import com.memecommerce.emoji.infra.constants.EmojiDdbConstants;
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
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.KeysAndAttributes;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.Select;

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
    // 1) 단건 조회 대상 ID 검증
    emojiValidator.validateId(id);

    // 2) DynamoDB 단건 조회 Key 생성
    Map<String, AttributeValue> key = Map.of(
        EmojiDdbConstants.ID, AttributeValue.builder().s(id).build());

    GetItemResponse response;
    try {
      // 3) PK 기반으로 이모지 팩 단건 조회
      response = dynamoDbClient.getItem(
          GetItemRequest.builder()
              .tableName(emojiTable)
              .key(key)
              .build());
    } catch (DynamoDbException ddbException) {
      // 4) DynamoDB 처리 실패를 도메인 예외로 변환
      throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
    }

    // 5) 조회 결과가 없으면 Optional.empty 반환
    if (response.item() == null || response.item().isEmpty()) {
      return Optional.empty();
    }

    // 6) 조회된 Item을 도메인 객체로 변환
    return Optional.of(EmojiItemMapper.toDomain(response.item()));
  }

  @Override
  public Map<String, EmojiPack> findByIds(Set<String> ids) {
    // 1) 다건 조회 대상 ID 목록 검증
    emojiValidator.validateFindByIds(ids);

    // 2) 조회 대상이 없으면 빈 Map 반환
    if (ids == null || ids.isEmpty()) {
      return Map.of();
    }

    Map<String, EmojiPack> result = new HashMap<>();

    // 3) 유효한 ID만 DynamoDB BatchGet Key 목록으로 변환
    List<Map<String, AttributeValue>> keys = ids.stream()
        .filter(id -> id != null && !id.isBlank())
        .map(id -> Map.of(EmojiDdbConstants.ID, AttributeValue.builder().s(id).build()))
        .toList();

    // 4) DynamoDB BatchGet 제한에 맞춰 100개 단위로 분할 조회
    for (int offset = 0; offset < keys.size(); offset += 100) {
      List<Map<String, AttributeValue>> chunk =
          keys.subList(offset, Math.min(offset + 100, keys.size()));

      // 5) 조회된 이모지 팩을 ID 기준 Map으로 적재
      batchGet(chunk).forEach(emoji -> result.put(emoji.getId(), emoji));
    }

    // 6) 조회 결과 반환
    return result;
  }

  @Override
  public Map<String, EmojiPack> findActivePacksByImageIds(Set<String> ids) {
    emojiValidator.validateFindByIds(ids);
    if (ids == null || ids.isEmpty()) return Map.of();

    Set<String> targetIds = ids.stream()
        .filter(id -> id != null && !id.isBlank())
        .collect(java.util.stream.Collectors.toSet());
    if (targetIds.isEmpty()) return Map.of();

    Map<String, EmojiPack> result = new HashMap<>();
    Map<String, AttributeValue> exclusiveStartKey = null;

    do {
      QueryRequest.Builder builder = QueryRequest.builder()
          .tableName(emojiTable)
          .indexName(INDEX_ALL_BY_CREATED_AT)
          .keyConditionExpression(NAME_STATUS + " = " + VALUE_STATUS)
          .filterExpression(NAME_IS_DELETED + " = " + VALUE_IS_DELETED)
          .projectionExpression(createImageLookupProjectionExpression())
          .expressionAttributeNames(createImageLookupExpressionAttributeNames())
          .expressionAttributeValues(Map.of(
              VALUE_STATUS, AttributeValue.builder()
                  .s(EmojiPackStatus.ACTIVE.getCode())
                  .build(),
              VALUE_IS_DELETED, AttributeValue.builder()
                  .bool(false)
                  .build()));

      if (exclusiveStartKey != null && !exclusiveStartKey.isEmpty()) {
        builder.exclusiveStartKey(exclusiveStartKey);
      }

      QueryResponse response;
      try {
        // 1) ACTIVE 파티션만 조회하고, pack 내부 이미지 목록에서 요청 image id를 찾는다.
        response = dynamoDbClient.query(builder.build());
      } catch (DynamoDbException ddbException) {
        throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
      }

      for (Map<String, AttributeValue> item : response.items()) {
        EmojiPack emojiPack = EmojiItemMapper.toDomain(item);
        for (EmojiImageRef imageRef : safeImageRefs(emojiPack)) {
          if (targetIds.contains(imageRef.getId())) {
            result.put(imageRef.getId(), emojiPack);
          }
        }
      }

      exclusiveStartKey = response.lastEvaluatedKey();
    } while (result.size() < targetIds.size()
        && exclusiveStartKey != null
        && !exclusiveStartKey.isEmpty());

    return result;
  }

  private List<EmojiPack> batchGet(List<Map<String, AttributeValue>> keys) {
    // 1) 조회 Key가 없으면 빈 목록 반환
    if (keys == null || keys.isEmpty()) {
      return List.of();
    }

    // 2) BatchGet 요청 테이블과 Key 목록 구성
    Map<String, KeysAndAttributes> requestItems =
        Map.of(emojiTable, KeysAndAttributes.builder().keys(keys).build());

    BatchGetItemResponse response;
    List<EmojiPack> result = new java.util.ArrayList<>();

    do {
      try {
        // 3) DynamoDB BatchGet 요청 실행
        response = dynamoDbClient.batchGetItem(
            BatchGetItemRequest.builder().requestItems(requestItems).build());
      } catch (DynamoDbException ddbException) {
        // 4) DynamoDB 처리 실패를 도메인 예외로 변환
        throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
      }

      // 5) 조회된 Item을 도메인 객체로 변환 후 결과 목록에 추가
      response.responses().getOrDefault(emojiTable, List.of()).stream()
          .map(EmojiItemMapper::toDomain)
          .forEach(result::add);

      // 6) 미처리 Key가 있으면 다음 루프에서 재시도
      requestItems = response.unprocessedKeys();
    } while (requestItems != null && !requestItems.isEmpty());

    // 7) BatchGet 최종 결과 반환
    return result;
  }

  @Override
  public PageResult<GetSummarizedEmojiResult> getSummaryPage(GetEmojiSummaryQuery query) {
    // 1) 이모지 요약 페이지 조회 Query 검증
    emojiValidator.validateGetSummaries(query);

    // 2) 조회 조건에 맞는 인덱스, 키 조건, 필터 조건 결정
    QueryPlan plan = resolvePlan(query);

    // 3) QueryPlan을 기반으로 DynamoDB Query 요청 생성
    QueryRequest.Builder builder = QueryRequest.builder()
        .tableName(emojiTable)
        .indexName(plan.indexName())
        .keyConditionExpression(plan.keyConditionExpression())
        .expressionAttributeNames(createExpressionAttributeNames())
        .expressionAttributeValues(plan.expressionAttributeValues())
        .projectionExpression(PROJECTION_SUMMARY)
        .scanIndexForward(plan.scanIndexForward())
        .limit(query.getSize());

    // 4) 필터 조건이 있으면 Query 요청에 필터 표현식 추가
    if (plan.filterExpression() != null && !plan.filterExpression().isBlank())
      builder.filterExpression(plan.filterExpression());

    // 5) 커서가 있으면 ExclusiveStartKey로 변환해 다음 페이지부터 조회
    Map<String, AttributeValue> exclusiveStartKey = emojiCursorCodec.decode(query.getCursor());
    if (exclusiveStartKey != null && !exclusiveStartKey.isEmpty())
      builder.exclusiveStartKey(exclusiveStartKey);

    QueryResponse response;
    try {
      // 6) DynamoDB Query 요청 실행
      response = dynamoDbClient.query(builder.build());
    } catch (DynamoDbException ddbException) {
      // 7) DynamoDB 처리 실패를 도메인 예외로 변환
      throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
    }

    // 8) 조회된 Item을 요약 결과 객체로 변환
    List<GetSummarizedEmojiResult> items = response.items().stream()
        .map(GetEmojiItemMapper::toGetSummarizedEmojiResult)
        .toList();

    // 9) LastEvaluatedKey를 다음 페이지 커서로 인코딩
    String nextCursor = emojiCursorCodec.encode(response.lastEvaluatedKey());

    // 10) 페이지 결과 반환
    return PageResult.<GetSummarizedEmojiResult>builder()
        .items(items)
        .nextCursor(nextCursor)
        .hasMore(nextCursor != null)
        .build();
  }

  @Override
  public int getMyEmojiTotalCount(String ownerSub) {
    emojiValidator.validateOwnerSub(ownerSub);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(VALUE_OWNER_SUB, AttributeValue.builder()
        .s(ownerSub)
        .build());
    values.put(VALUE_IS_DELETED, AttributeValue.builder()
        .bool(false)
        .build());

    Map<String, AttributeValue> exclusiveStartKey = null;
    int totalCount = 0;

    do {
      QueryRequest.Builder builder = QueryRequest.builder()
          .tableName(emojiTable)
          .indexName(INDEX_OWNER_BY_CREATED_AT)
          .keyConditionExpression(NAME_OWNER_SUB + " = " + VALUE_OWNER_SUB)
          .filterExpression(NAME_IS_DELETED + " = " + VALUE_IS_DELETED)
          .expressionAttributeNames(Map.of(
              NAME_OWNER_SUB, EmojiDdbConstants.OWNER_SUB,
              NAME_IS_DELETED, EmojiDdbConstants.IS_DELETED))
          .expressionAttributeValues(values)
          .select(Select.COUNT);

      if (exclusiveStartKey != null && !exclusiveStartKey.isEmpty()) {
        builder.exclusiveStartKey(exclusiveStartKey);
      }

      QueryResponse response;
      try {
        response = dynamoDbClient.query(builder.build());
      } catch (DynamoDbException ddbException) {
        throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
      }

      totalCount += response.count();
      exclusiveStartKey = response.lastEvaluatedKey();
    } while (exclusiveStartKey != null && !exclusiveStartKey.isEmpty());

    return totalCount;
  }

  private QueryPlan resolvePlan(GetEmojiSummaryQuery query) {
    // 1) 내 이모지 조회 여부 확인
    boolean ownerOnly = Boolean.TRUE.equals(query.isMine());

    // 2) 상태 조건 조회 여부 확인
    boolean activeOnly = isActiveOnly(query);

    // 3) 최신순 조회 여부 확인
    boolean latestFirst = isLatestFirst(query);

    // 4) 내 이모지 + 특정 상태 조회인 경우 owner GSI와 상태 필터 사용
    if (ownerOnly && activeOnly) {
      Map<String, AttributeValue> values = new HashMap<>();
      values.put(VALUE_OWNER_SUB, AttributeValue.builder()
          .s(query.getOwnerSub())
          .build());
      values.put(VALUE_STATUS, AttributeValue.builder()
          .s(query.getStatus().getCode())
          .build());
      values.put(VALUE_IS_DELETED, AttributeValue.builder()
          .bool(false)
          .build());

      return new QueryPlan(
          INDEX_OWNER_BY_CREATED_AT,
          NAME_OWNER_SUB + " = " + VALUE_OWNER_SUB,
          NAME_STATUS + " = " + VALUE_STATUS + " AND " + NAME_IS_DELETED + " = " + VALUE_IS_DELETED,
          values,
          !latestFirst
      );
    }

    // 5) 내 이모지만 조회하는 경우 owner GSI와 삭제 제외 필터 사용
    if (ownerOnly) {
      Map<String, AttributeValue> values = new HashMap<>();
      values.put(VALUE_OWNER_SUB, AttributeValue.builder()
          .s(query.getOwnerSub())
          .build());
      values.put(VALUE_IS_DELETED, AttributeValue.builder()
          .bool(false)
          .build());

      return new QueryPlan(
          INDEX_OWNER_BY_CREATED_AT,
          NAME_OWNER_SUB + " = " + VALUE_OWNER_SUB,
          NAME_IS_DELETED + " = " + VALUE_IS_DELETED,
          values,
          !latestFirst
      );
    }

    // 6) 특정 상태만 조회하는 경우 전체 GSI와 삭제 제외 필터 사용
    if (activeOnly) {
      Map<String, AttributeValue> values = new HashMap<>();
      values.put(VALUE_STATUS, AttributeValue.builder()
          .s(query.getStatus().getCode())
          .build());
      values.put(VALUE_IS_DELETED, AttributeValue.builder()
          .bool(false)
          .build());

      return new QueryPlan(
          INDEX_ALL_BY_CREATED_AT,
          NAME_STATUS + " = " + VALUE_STATUS,
          NAME_IS_DELETED + " = " + VALUE_IS_DELETED,
          values,
          !latestFirst
      );
    }

    // 7) 공개 목록 기본 조회는 ACTIVE 상태와 삭제 제외 조건으로 제한
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(VALUE_STATUS, AttributeValue.builder()
        .s(EmojiPackStatus.ACTIVE.getCode())
        .build());
    values.put(VALUE_IS_DELETED, AttributeValue.builder()
        .bool(false)
        .build());

    return new QueryPlan(
        INDEX_ALL_BY_CREATED_AT,
        NAME_STATUS + " = " + VALUE_STATUS,
        NAME_IS_DELETED + " = " + VALUE_IS_DELETED,
        values,
        !latestFirst
    );
  }

  private Map<String, String> createExpressionAttributeNames() {
    // 1) Projection/Condition/Filter에서 사용할 ExpressionAttributeNames 구성
    Map<String, String> names = new HashMap<>();
    names.put(NAME_STATUS, EmojiDdbConstants.STATUS);
    names.put(NAME_ID, EmojiDdbConstants.ID);
    names.put(NAME_NAME, EmojiDdbConstants.NAME);
    names.put(NAME_DESCRIPTION, EmojiDdbConstants.DESCRIPTION);
    names.put(NAME_OWNER_SUB, EmojiDdbConstants.OWNER_SUB);
    names.put(NAME_PRIMARY_IMAGE_KEY, EmojiDdbConstants.PRIMARY_IMAGE_KEY);
    names.put(NAME_CREATED_AT, EmojiDdbConstants.CREATED_AT);
    names.put(NAME_IS_DELETED, EmojiDdbConstants.IS_DELETED);
    return names;
  }

  private String createImageLookupProjectionExpression() {
    return NAME_ID + ", "
        + NAME_NAME + ", "
        + NAME_DESCRIPTION + ", "
        + NAME_OWNER_SUB + ", "
        + NAME_STATUS + ", "
        + NAME_PRIMARY_IMAGE_KEY + ", "
        + NAME_CREATED_AT + ", "
        + NAME_UPDATED_AT + ", "
        + NAME_IS_DELETED + ", "
        + NAME_VER + ", "
        + NAME_EMOJI_IMAGE_REFS;
  }

  private Map<String, String> createImageLookupExpressionAttributeNames() {
    Map<String, String> names = new HashMap<>();
    names.put(NAME_ID, EmojiDdbConstants.ID);
    names.put(NAME_NAME, EmojiDdbConstants.NAME);
    names.put(NAME_DESCRIPTION, EmojiDdbConstants.DESCRIPTION);
    names.put(NAME_OWNER_SUB, EmojiDdbConstants.OWNER_SUB);
    names.put(NAME_STATUS, EmojiDdbConstants.STATUS);
    names.put(NAME_PRIMARY_IMAGE_KEY, EmojiDdbConstants.PRIMARY_IMAGE_KEY);
    names.put(NAME_CREATED_AT, EmojiDdbConstants.CREATED_AT);
    names.put(NAME_UPDATED_AT, EmojiDdbConstants.UPDATED_AT);
    names.put(NAME_IS_DELETED, EmojiDdbConstants.IS_DELETED);
    names.put(NAME_VER, EmojiDdbConstants.VER);
    names.put(NAME_EMOJI_IMAGE_REFS, EmojiDdbConstants.EMOJI_IMAGE_REFS);
    return names;
  }

  private List<EmojiImageRef> safeImageRefs(EmojiPack emojiPack) {
    if (emojiPack == null || emojiPack.getEmojiImageRefs() == null) return List.of();
    return emojiPack.getEmojiImageRefs();
  }

  private boolean isActiveOnly(GetEmojiSummaryQuery query) {
    // 1) 상태 조건이 있으면 특정 상태 조회로 판단
    return query.getStatus() != null;
  }

  private boolean isLatestFirst(GetEmojiSummaryQuery query) {
    // 1) 정렬 조건이 없으면 최신순을 기본값으로 사용
    if (query.getSort() == null) return true;

    // 2) OLDEST가 아니면 최신순으로 판단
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

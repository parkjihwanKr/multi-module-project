package com.memecommerce.promotion.infra.repository;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.platform.aws.ddb.codec.CursorCodec;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.infra.constants.PromotionDdbConstants;
import com.memecommerce.promotion.infra.mapper.PromotionItemMapper;
import com.memecommerce.promotion.infra.validator.PromotionValidator;
import com.memecommerce.promotion.port.repository.PromotionQueryRepositoryV1;
import com.memecommerce.promotion.port.usecase.query.GetMyPromotionPageQuery;
import com.memecommerce.promotion.port.usecase.query.GetPromotionListQuery;
import com.memecommerce.promotion.port.usecase.query.GetPromotionSummaryPageQuery;
import com.memecommerce.promotion.port.usecase.request.GetMyPromotionPageRequest;
import com.memecommerce.promotion.port.usecase.request.GetPromotionSummaryPageRequest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

public class PromotionQueryRepositoryImplV1 implements PromotionQueryRepositoryV1 {
  private final String table;
  private final DynamoDbClient dynamoDbClient;
  private final PromotionValidator validator;

  public PromotionQueryRepositoryImplV1(
      String table, DynamoDbClient dynamoDbClient, PromotionValidator validator) {
    this.validator = validator;
    this.table = PromotionRepositorySupport.requireTable(table);
    this.dynamoDbClient =
        PromotionRepositorySupport.requireDynamoDbClient(dynamoDbClient);
  }

  @Override
  public Optional<Promotion> getById(String id) {
    // 1) 조회 식별자는 infra validator에서 먼저 검증한다.
    validator.validateGetById(id);

    // 2) 기본 키 기반으로 Promotion 단건을 조회한다.
    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
                GetItemRequest.builder()
                    .tableName(table)
                    .key(Map.of(PromotionDdbConstants.FIELD_ID, stringAttr(id)))
                    .build())
            .item();

    // 3) 조회 결과가 없으면 빈 Optional을 반환한다.
    if (item == null || item.isEmpty()) return Optional.empty();

    // 4) DynamoDB Item을 Promotion 도메인으로 변환한다.
    return Optional.of(PromotionItemMapper.toDomain(item));
  }

  @Override
  public List<Promotion> getList(GetPromotionListQuery query) {
    // 1) 목록 조회 조건은 infra validator에서 먼저 검증한다.
    validator.validateGetList(query);

    // 2) DynamoDB QueryExpression 구성 요소를 초기화한다.
    Map<String, String> names = new HashMap<>();
    Map<String, AttributeValue> values = new HashMap<>();
    List<String> filters = new ArrayList<>();

    // 3) 공통 조회 필드명을 매핑한다.
    names.put(PromotionDdbConstants.NAME_STATUS, PromotionDdbConstants.FIELD_STATUS);
    names.put(PromotionDdbConstants.NAME_START_AT, PromotionDdbConstants.FIELD_START_AT);
    names.put(PromotionDdbConstants.NAME_END_AT, PromotionDdbConstants.FIELD_END_AT);
    names.put(PromotionDdbConstants.NAME_DELETED_AT, PromotionDdbConstants.FIELD_DELETED_AT);

    // 4) 상태와 노출 기준 시각 조건 값을 매핑한다.
    values.put(PromotionDdbConstants.VALUE_STATUS, PromotionItemMapper.statusAttr(query.getStatus()));
    values.put(
        PromotionDdbConstants.VALUE_DISPLAY_AT,
        PromotionItemMapper.instantEpochMillisAttr(query.getDisplayAt()));

    // 5) 노출 가능한 Promotion만 필터링한다.
    filters.add(PromotionDdbConstants.NAME_END_AT + " >= " + PromotionDdbConstants.VALUE_DISPLAY_AT);
    filters.add("attribute_not_exists(" + PromotionDdbConstants.NAME_DELETED_AT + ")");

    // 6) 상품 ID 조건이 있으면 필터를 추가한다.
    if (query.getProductId() != null && !query.getProductId().isBlank()) {
      names.put(PromotionDdbConstants.NAME_PRODUCT_ID, PromotionDdbConstants.FIELD_PRODUCT_ID);
      values.put(PromotionDdbConstants.VALUE_PRODUCT_ID, stringAttr(query.getProductId()));
      filters.add(
          PromotionDdbConstants.NAME_PRODUCT_ID
              + " = "
              + PromotionDdbConstants.VALUE_PRODUCT_ID);
    }

    // 7) Promotion 타입 조건이 있으면 필터를 추가한다.
    if (query.getType() != null && !query.getType().isBlank()) {
      names.put(PromotionDdbConstants.NAME_TYPE, PromotionDdbConstants.FIELD_TYPE);
      values.put(PromotionDdbConstants.VALUE_TYPE, stringAttr(query.getType()));
      filters.add(
          PromotionDdbConstants.NAME_TYPE
              + " = "
              + PromotionDdbConstants.VALUE_TYPE);
    }

    // 8) GSI 기반 페이지 조회를 수행한다.
    List<Promotion> promotions = new ArrayList<>();
    Map<String, AttributeValue> lastEvaluatedKey = null;
    do {
      QueryRequest request =
          QueryRequest.builder()
              .tableName(table)
              .indexName(PromotionDdbConstants.INDEX_STATUS_START_AT)
              .keyConditionExpression(PromotionDdbConstants.KEY_CONDITION_STATUS_AND_START_AT_LTE)
              .filterExpression(String.join(" AND ", filters))
              .expressionAttributeNames(names)
              .expressionAttributeValues(values)
              .exclusiveStartKey(lastEvaluatedKey)
              .scanIndexForward(true)
              .limit(query.getSize())
              .build();

      // 9) 조회 결과를 Promotion 도메인 목록으로 변환한다.
      QueryResponse response = dynamoDbClient.query(request);
      response.items().stream()
          .map(PromotionItemMapper::toDomain)
          .forEach(promotions::add);

      // 10) 다음 페이지 조회를 위한 LastEvaluatedKey를 갱신한다.
      lastEvaluatedKey = response.lastEvaluatedKey();
    } while (promotions.size() < query.getSize()
        && lastEvaluatedKey != null
        && !lastEvaluatedKey.isEmpty());

    // 11) 요청 크기만큼만 잘라서 반환한다.
    return promotions.stream()
        .limit(query.getSize())
        .toList();
  }

  @Override
  public PageResult<Promotion> getPromotionSummaryPage(GetPromotionSummaryPageQuery query) {
    // 1) 조회 조건 검증
    validator.requireNonNull("query", query);
    validator.requireNonNull("pageRequest", query.getPageRequest());
    validator.requireNonNull(PromotionDdbConstants.FIELD_STATUS, query.getStatus());
    validator.requireNonNull("displayAt", query.getDisplayAt());

    int size =
        query.getPageRequest().clampSize(
            GetPromotionSummaryPageRequest.DEFAULT_SIZE,
            GetPromotionSummaryPageRequest.MAX_SIZE);

    // 2) ACTIVE Promotion 페이지 조회 조건 구성
    Map<String, String> names = new HashMap<>();
    names.put(PromotionDdbConstants.NAME_STATUS, PromotionDdbConstants.FIELD_STATUS);
    names.put(PromotionDdbConstants.NAME_START_AT, PromotionDdbConstants.FIELD_START_AT);
    names.put(PromotionDdbConstants.NAME_END_AT, PromotionDdbConstants.FIELD_END_AT);
    names.put(PromotionDdbConstants.NAME_DELETED_AT, PromotionDdbConstants.FIELD_DELETED_AT);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(PromotionDdbConstants.VALUE_STATUS, PromotionItemMapper.statusAttr(query.getStatus()));
    values.put(
        PromotionDdbConstants.VALUE_DISPLAY_AT,
        PromotionItemMapper.instantEpochMillisAttr(query.getDisplayAt()));

    List<String> filters = new ArrayList<>();
    filters.add(PromotionDdbConstants.NAME_END_AT + " >= " + PromotionDdbConstants.VALUE_DISPLAY_AT);
    filters.add("attribute_not_exists(" + PromotionDdbConstants.NAME_DELETED_AT + ")");

    List<Promotion> promotions = new ArrayList<>();
    Map<String, AttributeValue> lastEvaluatedKey =
        CursorCodec.decode(query.getPageRequest().getCursor());

    // 3) 노출 가능한 Promotion을 시작 시각 오름차순으로 조회
    do {
      QueryRequest.Builder requestBuilder =
          QueryRequest.builder()
              .tableName(table)
              .indexName(PromotionDdbConstants.INDEX_STATUS_START_AT)
              .keyConditionExpression(PromotionDdbConstants.KEY_CONDITION_STATUS_AND_START_AT_LTE)
              .filterExpression(String.join(" AND ", filters))
              .expressionAttributeNames(names)
              .expressionAttributeValues(values)
              .scanIndexForward(true)
              .limit(size - promotions.size());

      if (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty()) {
        requestBuilder.exclusiveStartKey(lastEvaluatedKey);
      }

      QueryResponse response = dynamoDbClient.query(requestBuilder.build());
      response.items().stream()
          .map(PromotionItemMapper::toDomain)
          .forEach(promotions::add);

      lastEvaluatedKey = response.lastEvaluatedKey();
    } while (promotions.size() < size
        && lastEvaluatedKey != null
        && !lastEvaluatedKey.isEmpty());

    // 4) 다음 페이지 커서와 함께 반환
    return PageResult.of(
        promotions.stream()
            .limit(size)
            .toList(),
        CursorCodec.encode(lastEvaluatedKey));
  }

  @Override
  public PageResult<Promotion> getMyPromotionPage(GetMyPromotionPageQuery query) {
    // 1) 조회 조건 검증
    validator.requireNonBlank("sub", query.getSub());
    validator.requireNonNull("pageRequest", query.getPageRequest());

    int size =
        query.getPageRequest().clampSize(
            GetMyPromotionPageRequest.DEFAULT_SIZE,
            GetMyPromotionPageRequest.MAX_SIZE);

    // 2) userSub GSI 조회 조건 구성
    Map<String, String> names = new HashMap<>();
    names.put(PromotionDdbConstants.NAME_USER_SUB, PromotionDdbConstants.FIELD_USER_SUB);
    names.put(PromotionDdbConstants.NAME_DELETED_AT, PromotionDdbConstants.FIELD_DELETED_AT);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(PromotionDdbConstants.VALUE_USER_SUB, stringAttr(query.getSub()));

    List<Promotion> promotions = new ArrayList<>();
    Map<String, AttributeValue> lastEvaluatedKey
        = CursorCodec.decode(query.getPageRequest().getCursor());

    // 3) 삭제되지 않은 내 Promotion을 최신순으로 조회
    do {
      QueryRequest.Builder requestBuilder =
          QueryRequest.builder()
              .tableName(table)
              .indexName(PromotionDdbConstants.INDEX_USER_SUB_CREATED_AT)
              .keyConditionExpression(
                  PromotionDdbConstants.NAME_USER_SUB
                      + " = "
                      + PromotionDdbConstants.VALUE_USER_SUB)
              .filterExpression(
                  "attribute_not_exists(" + PromotionDdbConstants.NAME_DELETED_AT + ")")
              .expressionAttributeNames(names)
              .expressionAttributeValues(values)
              .scanIndexForward(false)
              .limit(size - promotions.size());

      if (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty()) {
        requestBuilder.exclusiveStartKey(lastEvaluatedKey);
      }

      QueryResponse response = dynamoDbClient.query(requestBuilder.build());
      response.items().stream()
          .map(PromotionItemMapper::toDomain)
          .forEach(promotions::add);

      lastEvaluatedKey = response.lastEvaluatedKey();
    } while (promotions.size() < size
        && lastEvaluatedKey != null
        && !lastEvaluatedKey.isEmpty());

    // 4) 다음 페이지 커서와 함께 반환
    String nextCursor = CursorCodec.encode(lastEvaluatedKey);
    return PageResult.of(
        promotions.stream()
            .limit(size)
            .toList(),
        nextCursor);
  }

  @Override
  public List<Promotion> getSoftDeleteTargets(Instant now) {
    // 1) 기준 시각을 검증한다.
    validator.requireNonNull("now", now);

    // 2) 365일 이상 수정되지 않은 Promotion을 소프트 삭제 후보로 본다.
    Instant updatedAtThreshold = now.minus(365, ChronoUnit.DAYS);

    // 3) retention 조회에 필요한 필드명을 매핑한다.
    Map<String, String> names =
        Map.of(
            PromotionDdbConstants.NAME_STATUS, PromotionDdbConstants.FIELD_STATUS,
            PromotionDdbConstants.NAME_UPDATED_AT, PromotionDdbConstants.FIELD_UPDATED_AT,
            PromotionDdbConstants.NAME_DELETED_AT, PromotionDdbConstants.FIELD_DELETED_AT);

    // 4) 아직 삭제되지 않은 Promotion만 소프트 삭제 후보로 조회한다.
    return queryRetentionTargets(
        updatedAtThreshold,
        names,
        "attribute_not_exists(" + PromotionDdbConstants.NAME_DELETED_AT + ")");
  }

  @Override
  public List<Promotion> getHardDeleteTargets(Instant now) {
    // 1) 기준 시각을 검증한다.
    validator.requireNonNull("now", now);

    // 2) 삭제된 지 180일이 지난 Promotion을 하드 삭제 후보로 본다.
    Instant deletedAtThreshold = now.minus(180, ChronoUnit.DAYS);

    // 3) retention 조회에 필요한 필드명을 매핑한다.
    Map<String, String> names =
        Map.of(
            PromotionDdbConstants.NAME_STATUS, PromotionDdbConstants.FIELD_STATUS,
            PromotionDdbConstants.NAME_UPDATED_AT, PromotionDdbConstants.FIELD_UPDATED_AT,
            PromotionDdbConstants.NAME_DELETED_AT, PromotionDdbConstants.FIELD_DELETED_AT);

    // 4) deletedAt이 임계 시각 이전인 Promotion만 하드 삭제 후보로 조회한다.
    return queryRetentionTargets(
        deletedAtThreshold,
        names,
        PromotionDdbConstants.NAME_DELETED_AT
            + " <= "
            + PromotionDdbConstants.VALUE_DELETED_AT_THRESHOLD);
  }

  @Override
  public List<Promotion> getMyList(String sub) {
    // 1) 사용자 식별자를 검증한다.
    validator.requireNonNull("sub", sub);

    // 2) 내 Promotion 목록 조회에 필요한 필드명을 매핑한다.
    Map<String, String> names = new HashMap<>();
    names.put(PromotionDdbConstants.NAME_USER_SUB, PromotionDdbConstants.FIELD_USER_SUB);
    names.put(PromotionDdbConstants.NAME_DELETED_AT, PromotionDdbConstants.FIELD_DELETED_AT);

    // 3) 내 Promotion 목록 조회에 필요한 조건 값을 매핑한다.
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(PromotionDdbConstants.VALUE_USER_SUB, stringAttr(sub));

    // 4) userSub GSI 기반으로 삭제되지 않은 내 Promotion 목록을 조회한다.
    List<Promotion> promotions = new ArrayList<>();
    Map<String, AttributeValue> lastEvaluatedKey = null;
    do {
      QueryRequest request =
          QueryRequest.builder()
              .tableName(table)
              .indexName(PromotionDdbConstants.INDEX_USER_SUB_CREATED_AT)
              .keyConditionExpression(
                  PromotionDdbConstants.NAME_USER_SUB
                      + " = "
                      + PromotionDdbConstants.VALUE_USER_SUB)
              .filterExpression(
                  "attribute_not_exists(" + PromotionDdbConstants.NAME_DELETED_AT + ")")
              .expressionAttributeNames(names)
              .expressionAttributeValues(values)
              .exclusiveStartKey(lastEvaluatedKey)
              .scanIndexForward(false)
              .build();

      // 5) 조회 결과를 Promotion 도메인 목록으로 변환한다.
      QueryResponse response = dynamoDbClient.query(request);
      response.items().stream()
          .map(PromotionItemMapper::toDomain)
          .forEach(promotions::add);

      // 6) 다음 페이지 조회를 위한 LastEvaluatedKey를 갱신한다.
      lastEvaluatedKey = response.lastEvaluatedKey();
    } while (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty());

    // 7) 조회된 내 Promotion 목록을 반환한다.
    return promotions;
  }

  @Override
  public int countOverlappingRegistrationPeriod(
      PromotionType type, Instant startAt, Instant endAt) {
    validator.requireNonNull("type", type);
    validator.requireNonNull("startAt", startAt);
    validator.requireNonNull("endAt", endAt);

    Map<String, String> names =
        Map.of(
            PromotionDdbConstants.NAME_STATUS, PromotionDdbConstants.FIELD_STATUS,
            PromotionDdbConstants.NAME_START_AT, PromotionDdbConstants.FIELD_START_AT,
            PromotionDdbConstants.NAME_END_AT, PromotionDdbConstants.FIELD_END_AT,
            PromotionDdbConstants.NAME_TYPE, PromotionDdbConstants.FIELD_TYPE,
            PromotionDdbConstants.NAME_DELETED_AT, PromotionDdbConstants.FIELD_DELETED_AT);

    int total = 0;
    for (PromotionStatus status : registrationCandidateStatuses()) {
      Map<String, AttributeValue> values =
          Map.of(
              PromotionDdbConstants.VALUE_STATUS,
              PromotionItemMapper.statusAttr(status),
              PromotionDdbConstants.VALUE_DISPLAY_AT,
              PromotionItemMapper.instantEpochMillisAttr(endAt),
              PromotionDdbConstants.VALUE_START_AT,
              PromotionItemMapper.instantEpochMillisAttr(startAt),
              PromotionDdbConstants.VALUE_TYPE,
              stringAttr(type.getCode()));

      Map<String, AttributeValue> lastEvaluatedKey = null;
      do {
        QueryRequest request =
            QueryRequest.builder()
                .tableName(table)
                .indexName(PromotionDdbConstants.INDEX_STATUS_START_AT)
                .keyConditionExpression(PromotionDdbConstants.KEY_CONDITION_STATUS_AND_START_AT_LTE)
                .filterExpression(
                    PromotionDdbConstants.NAME_END_AT
                        + " >= "
                        + PromotionDdbConstants.VALUE_START_AT
                        + " AND "
                        + PromotionDdbConstants.NAME_TYPE
                        + " = "
                        + PromotionDdbConstants.VALUE_TYPE
                        + " AND attribute_not_exists("
                        + PromotionDdbConstants.NAME_DELETED_AT
                        + ")")
                .expressionAttributeNames(names)
                .expressionAttributeValues(values)
                .exclusiveStartKey(lastEvaluatedKey)
                .build();

        QueryResponse response = dynamoDbClient.query(request);
        total += response.count();
        lastEvaluatedKey = response.lastEvaluatedKey();
      } while (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty());
    }

    return total;
  }

  private static List<PromotionStatus> registrationCandidateStatuses() {
    return List.of(
        PromotionStatus.PAYMENT_PENDING,
        PromotionStatus.REQUESTED,
        PromotionStatus.ACTIVE);
  }

  private List<Promotion> queryRetentionTargets(
      Instant updatedAtUpperBound,
      Map<String, String> names,
      String filterExpression) {
    // 1) retention 대상 Promotion 목록을 초기화한다.
    List<Promotion> promotions = new ArrayList<>();

    // 2) 모든 Promotion 상태를 순회하며 retention 대상 후보를 조회한다.
    for (PromotionStatus status : PromotionStatus.values()) {
      Map<String, AttributeValue> values =
          Map.of(
              PromotionDdbConstants.VALUE_STATUS,
              PromotionItemMapper.statusAttr(status),
              PromotionDdbConstants.VALUE_UPDATED_AT_CANDIDATE_THRESHOLD,
              PromotionItemMapper.instantEpochMillisAttr(updatedAtUpperBound),
              PromotionDdbConstants.VALUE_DELETED_AT_THRESHOLD,
              PromotionItemMapper.instantEpochMillisAttr(updatedAtUpperBound));

      Map<String, AttributeValue> lastEvaluatedKey = null;
      do {
        QueryRequest request =
            QueryRequest.builder()
                .tableName(table)
                .indexName(PromotionDdbConstants.INDEX_UPDATED_AT)
                .keyConditionExpression(
                    PromotionDdbConstants.KEY_CONDITION_STATUS_AND_UPDATED_AT_LTE)
                .filterExpression(filterExpression)
                .expressionAttributeNames(names)
                .expressionAttributeValues(values)
                .exclusiveStartKey(lastEvaluatedKey)
                .build();

        // 3) 조회 결과를 Promotion 도메인 목록으로 변환한다.
        QueryResponse response = dynamoDbClient.query(request);
        response.items().stream()
            .map(PromotionItemMapper::toDomain)
            .forEach(promotions::add);

        // 4) 다음 페이지 조회를 위한 LastEvaluatedKey를 갱신한다.
        lastEvaluatedKey = response.lastEvaluatedKey();
      } while (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty());
    }

    // 5) retention 대상 Promotion 목록을 반환한다.
    return promotions;
  }

  private static AttributeValue stringAttr(String value) {
    // 1) 문자열 값을 DynamoDB AttributeValue로 변환한다.
    return AttributeValue.builder().s(value).build();
  }
}

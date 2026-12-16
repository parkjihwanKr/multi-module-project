package com.memecommerce.promotion.infra.query.repository;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.platform.aws.ddb.codec.CursorCodec;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.entity.PromotionSummary;
import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.infra.ddb.constants.PromotionDdbExpressions;
import com.memecommerce.promotion.infra.ddb.mapper.PromotionItemMapper;
import com.memecommerce.promotion.infra.ddb.mapper.PromotionSummaryMapper;
import com.memecommerce.promotion.infra.ddb.schema.PromotionDdbSchema;
import com.memecommerce.promotion.infra.ddb.support.PromotionRepositorySupport;
import com.memecommerce.promotion.infra.query.validator.PromotionQueryValidator;
import com.memecommerce.promotion.port.query.usecase.GetMyPromotionPageQuery;
import com.memecommerce.promotion.port.query.usecase.GetPromotionListQuery;
import com.memecommerce.promotion.port.query.usecase.GetPromotionSummaryPageQuery;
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

public class PromotionQueryDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final PromotionQueryValidator validator;

  private static final int DEFAULT_SIZE = 5;
  private static final int MAX_SIZE = 5;

  public PromotionQueryDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String table, PromotionQueryValidator validator) {
    this.dynamoDbClient = PromotionRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = PromotionRepositorySupport.requireTable(table);
    this.validator = validator;
  }

  public Optional<Promotion> getById(String id) {
    // 1) 조회 식별자는 infra validator에서 먼저 검증한다.
    validator.validateGetById(id);

    // 2) 기본 키 기반으로 Promotion 단건을 조회한다.
    Map<String, AttributeValue> item =
        dynamoDbClient
            .getItem(
                GetItemRequest.builder()
                    .tableName(table)
                    .key(Map.of(PromotionDdbSchema.FIELD_ID, stringAttr(id)))
                    .build())
            .item();

    // 3) 조회 결과가 없으면 빈 Optional을 반환한다.
    if (item == null || item.isEmpty()) return Optional.empty();

    // 4) DynamoDB Item을 Promotion 도메인으로 변환한다.
    return Optional.of(PromotionItemMapper.toDomain(item));
  }

  public List<Promotion> getList(GetPromotionListQuery query) {
    // 1) 목록 조회 조건은 infra validator에서 먼저 검증한다.
    validator.validateGetList(query);

    // 2) DynamoDB QueryExpression 구성 요소를 초기화한다.
    Map<String, String> names = new HashMap<>();
    Map<String, AttributeValue> values = new HashMap<>();
    List<String> filters = new ArrayList<>();

    // 3) 공통 조회 필드명을 매핑한다.
    names.put(PromotionDdbExpressions.NAME_STATUS, PromotionDdbSchema.FIELD_STATUS);
    names.put(PromotionDdbExpressions.NAME_START_AT, PromotionDdbSchema.FIELD_START_AT);
    names.put(PromotionDdbExpressions.NAME_END_AT, PromotionDdbSchema.FIELD_END_AT);
    names.put(PromotionDdbExpressions.NAME_DELETED_AT, PromotionDdbSchema.FIELD_DELETED_AT);

    // 4) 상태와 노출 기준 시각 조건 값을 매핑한다.
    values.put(
        PromotionDdbExpressions.VALUE_STATUS, PromotionItemMapper.statusAttr(query.getStatus()));
    values.put(
        PromotionDdbExpressions.VALUE_DISPLAY_AT,
        PromotionItemMapper.instantEpochMillisAttr(query.getDisplayAt()));

    // 5) 노출 가능한 Promotion만 필터링한다.
    filters.add(PromotionDdbExpressions.filterEndAtGteDisplayAt());
    filters.add(PromotionDdbExpressions.filterNotDeleted());

    // 6) 상품 ID 조건이 있으면 필터를 추가한다.
    if (query.getProductId() != null && !query.getProductId().isBlank()) {
      names.put(PromotionDdbExpressions.NAME_TARGET_ID, PromotionDdbSchema.FIELD_TARGET_ID);
      values.put(PromotionDdbExpressions.VALUE_TARGET_ID, stringAttr(query.getProductId()));
      filters.add(PromotionDdbExpressions.filterTargetIdEquals());
    }

    // 7) Promotion 타입 조건이 있으면 필터를 추가한다.
    if (query.getType() != null && !query.getType().isBlank()) {
      names.put(PromotionDdbExpressions.NAME_TYPE, PromotionDdbSchema.FIELD_TYPE);
      values.put(PromotionDdbExpressions.VALUE_TYPE, stringAttr(query.getType()));
      filters.add(PromotionDdbExpressions.filterTypeEquals());
    }

    // 8) GSI 기반 페이지 조회를 수행한다.
    List<Promotion> promotions = new ArrayList<>();
    Map<String, AttributeValue> lastEvaluatedKey = null;
    do {
      QueryRequest request =
          QueryRequest.builder()
              .tableName(table)
              .indexName(PromotionDdbSchema.INDEX_STATUS_START_AT)
              .keyConditionExpression(PromotionDdbExpressions.keyStatusAndStartAtLte())
              .filterExpression(String.join(" AND ", filters))
              .expressionAttributeNames(names)
              .expressionAttributeValues(values)
              .exclusiveStartKey(lastEvaluatedKey)
              .scanIndexForward(true)
              .limit(query.getSize())
              .build();

      // 9) 조회 결과를 Promotion 도메인 목록으로 변환한다.
      QueryResponse response = dynamoDbClient.query(request);
      response.items().stream().map(PromotionItemMapper::toDomain).forEach(promotions::add);

      // 10) 다음 페이지 조회를 위한 LastEvaluatedKey를 갱신한다.
      lastEvaluatedKey = response.lastEvaluatedKey();
    } while (promotions.size() < query.getSize()
        && lastEvaluatedKey != null
        && !lastEvaluatedKey.isEmpty());

    // 11) 요청 크기만큼만 잘라서 반환한다.
    return promotions.stream().limit(query.getSize()).toList();
  }

  public PageResult<Promotion> getPromotionSummaryPage(GetPromotionSummaryPageQuery query) {
    // 1) 조회 조건 검증
    validator.requireNonNull("query", query);
    validator.requireNonNull("pageRequest", query.getPageRequest());
    validator.requireNonNull(PromotionDdbSchema.FIELD_STATUS, query.getStatus());
    validator.requireNonNull("displayAt", query.getDisplayAt());

    int size = query.getPageRequest().clampSize(DEFAULT_SIZE, MAX_SIZE);

    // 2) 상태별 Promotion 페이지 조회 조건 구성
    Map<String, String> names = new HashMap<>();
    names.put(PromotionDdbExpressions.NAME_STATUS, PromotionDdbSchema.FIELD_STATUS);
    names.put(PromotionDdbExpressions.NAME_DELETED_AT, PromotionDdbSchema.FIELD_DELETED_AT);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(
        PromotionDdbExpressions.VALUE_STATUS, PromotionItemMapper.statusAttr(query.getStatus()));
    List<String> filters = new ArrayList<>();
    filters.add(PromotionDdbExpressions.filterNotDeleted());
    boolean isInProgress = query.getStatus() == PromotionStatus.ACTIVE;
    if (isInProgress) {
      names.put(PromotionDdbExpressions.NAME_START_AT, PromotionDdbSchema.FIELD_START_AT);
      names.put(PromotionDdbExpressions.NAME_END_AT, PromotionDdbSchema.FIELD_END_AT);
      values.put(
          PromotionDdbExpressions.VALUE_DISPLAY_AT,
          PromotionItemMapper.instantEpochMillisAttr(query.getDisplayAt()));
      filters.add(0, PromotionDdbExpressions.filterEndAtGteDisplayAt());
    }

    List<Promotion> promotions = new ArrayList<>();
    Map<String, AttributeValue> lastEvaluatedKey =
        CursorCodec.decode(query.getPageRequest().getCursor());

    // 3) 상태에 맞는 Promotion을 시작 시각 오름차순으로 조회
    do {
      QueryRequest.Builder requestBuilder =
          QueryRequest.builder()
              .tableName(table)
              .indexName(PromotionDdbSchema.INDEX_STATUS_START_AT)
              .keyConditionExpression(
                  isInProgress
                      ? PromotionDdbExpressions.keyStatusAndStartAtLte()
                      : PromotionDdbExpressions.keyStatus())
              .filterExpression(String.join(" AND ", filters))
              .expressionAttributeNames(names)
              .expressionAttributeValues(values)
              .scanIndexForward(true)
              .limit(size - promotions.size());

      if (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty()) {
        requestBuilder.exclusiveStartKey(lastEvaluatedKey);
      }

      QueryResponse response = dynamoDbClient.query(requestBuilder.build());
      response.items().stream().map(PromotionItemMapper::toDomain).forEach(promotions::add);

      lastEvaluatedKey = response.lastEvaluatedKey();
    } while (promotions.size() < size && lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty());

    // 4) 다음 페이지 커서와 함께 반환
    return PageResult.of(
        promotions.stream().limit(size).toList(), CursorCodec.encode(lastEvaluatedKey));
  }

  public PageResult<Promotion> getMyPromotionPage(GetMyPromotionPageQuery query) {
    // 1) 조회 조건 검증
    validator.requireNonNull("pageRequest", query.getPageRequest());

    int size = query.getPageRequest().clampSize(DEFAULT_SIZE, MAX_SIZE);

    // 2) userSub GSI 조회 조건 구성
    Map<String, String> names = new HashMap<>();
    names.put(PromotionDdbExpressions.NAME_USER_SUB, PromotionDdbSchema.FIELD_USER_SUB);
    names.put(PromotionDdbExpressions.NAME_STATUS, PromotionDdbSchema.FIELD_STATUS);
    names.put(PromotionDdbExpressions.NAME_DELETED_AT, PromotionDdbSchema.FIELD_DELETED_AT);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(PromotionDdbExpressions.VALUE_USER_SUB, stringAttr(query.getSub()));
    if (query.getStatus() != null) {
      values.put(
          PromotionDdbExpressions.VALUE_STATUS, PromotionItemMapper.statusAttr(query.getStatus()));
    }

    List<Promotion> promotions = new ArrayList<>();
    Map<String, AttributeValue> lastEvaluatedKey =
        CursorCodec.decode(query.getPageRequest().getCursor());

    // 3) 삭제되지 않은 내 Promotion을 최신순으로 조회
    do {
      QueryRequest.Builder requestBuilder =
          QueryRequest.builder()
              .tableName(table)
              .indexName(PromotionDdbSchema.INDEX_USER_SUB_CREATED_AT)
              .keyConditionExpression(PromotionDdbExpressions.keyUserSub())
              .filterExpression(myPromotionFilter(query))
              .expressionAttributeNames(names)
              .expressionAttributeValues(values)
              .scanIndexForward(false)
              .limit(size - promotions.size());

      if (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty()) {
        requestBuilder.exclusiveStartKey(lastEvaluatedKey);
      }

      QueryResponse response = dynamoDbClient.query(requestBuilder.build());
      response.items().stream().map(PromotionItemMapper::toDomain).forEach(promotions::add);

      lastEvaluatedKey = response.lastEvaluatedKey();
    } while (promotions.size() < size && lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty());

    // 4) 다음 페이지 커서와 함께 반환
    String nextCursor = CursorCodec.encode(lastEvaluatedKey);
    return PageResult.of(promotions.stream().limit(size).toList(), nextCursor);
  }

  private static String myPromotionFilter(GetMyPromotionPageQuery query) {
    String filter =
        PromotionDdbExpressions.filterStatusExists()
            + " AND "
            + PromotionDdbExpressions.filterNotDeleted();
    return query.getStatus() == null
        ? filter
        : filter
            + " AND "
            + PromotionDdbExpressions.NAME_STATUS
            + " = "
            + PromotionDdbExpressions.VALUE_STATUS;
  }

  public Optional<PromotionSummary> getSummaryBySub(String sub) {

    Map<String, AttributeValue> item =
        dynamoDbClient
            .getItem(
                GetItemRequest.builder()
                    .tableName(table)
                    .key(
                        Map.of(PromotionDdbSchema.FIELD_ID, stringAttr(PromotionSummary.idOf(sub))))
                    .consistentRead(true)
                    .build())
            .item();

    if (item == null || item.isEmpty()) {
      return Optional.empty();
    }

    return Optional.ofNullable(PromotionSummaryMapper.toDomain(item));
  }

  public List<Promotion> getScheduleStartTargets(Instant now) {
    validator.requireNonNull("now", now);
    return queryScheduleTargets(PromotionStatus.COMING_SOON, now, false);
  }

  public List<Promotion> getScheduleEndTargets(Instant now) {
    validator.requireNonNull("now", now);
    return queryScheduleTargets(PromotionStatus.ACTIVE, now, true);
  }

  public List<Promotion> getSoftDeleteTargets(Instant now) {
    // 1) 기준 시각을 검증한다.
    validator.requireNonNull("now", now);

    // 2) 365일 이상 수정되지 않은 Promotion을 소프트 삭제 후보로 본다.
    Instant updatedAtThreshold = now.minus(365, ChronoUnit.DAYS);

    // 3) retention 조회에 필요한 필드명을 매핑한다.
    Map<String, String> names =
        Map.of(
            PromotionDdbExpressions.NAME_STATUS, PromotionDdbSchema.FIELD_STATUS,
            PromotionDdbExpressions.NAME_UPDATED_AT, PromotionDdbSchema.FIELD_UPDATED_AT,
            PromotionDdbExpressions.NAME_DELETED_AT, PromotionDdbSchema.FIELD_DELETED_AT);

    // 4) 아직 삭제되지 않은 Promotion만 소프트 삭제 후보로 조회한다.
    return queryRetentionTargets(
        updatedAtThreshold, names, PromotionDdbExpressions.filterNotDeleted());
  }

  public List<Promotion> getHardDeleteTargets(Instant now) {
    // 1) 기준 시각을 검증한다.
    validator.requireNonNull("now", now);

    // 2) 삭제된 지 180일이 지난 Promotion을 하드 삭제 후보로 본다.
    Instant deletedAtThreshold = now.minus(180, ChronoUnit.DAYS);

    // 3) retention 조회에 필요한 필드명을 매핑한다.
    Map<String, String> names =
        Map.of(
            PromotionDdbExpressions.NAME_STATUS, PromotionDdbSchema.FIELD_STATUS,
            PromotionDdbExpressions.NAME_UPDATED_AT, PromotionDdbSchema.FIELD_UPDATED_AT,
            PromotionDdbExpressions.NAME_DELETED_AT, PromotionDdbSchema.FIELD_DELETED_AT);

    // 4) deletedAt이 임계 시각 이전인 Promotion만 하드 삭제 후보로 조회한다.
    return queryRetentionTargets(
        deletedAtThreshold, names, PromotionDdbExpressions.filterDeletedAtLte());
  }

  public List<Promotion> getMyList(String sub) {
    // 1) 사용자 식별자를 검증한다.
    validator.requireNonNull("sub", sub);

    // 2) 내 Promotion 목록 조회에 필요한 필드명을 매핑한다.
    Map<String, String> names = new HashMap<>();
    names.put(PromotionDdbExpressions.NAME_USER_SUB, PromotionDdbSchema.FIELD_USER_SUB);
    names.put(PromotionDdbExpressions.NAME_DELETED_AT, PromotionDdbSchema.FIELD_DELETED_AT);

    // 3) 내 Promotion 목록 조회에 필요한 조건 값을 매핑한다.
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(PromotionDdbExpressions.VALUE_USER_SUB, stringAttr(sub));

    // 4) userSub GSI 기반으로 삭제되지 않은 내 Promotion 목록을 조회한다.
    List<Promotion> promotions = new ArrayList<>();
    Map<String, AttributeValue> lastEvaluatedKey = null;
    do {
      QueryRequest request =
          QueryRequest.builder()
              .tableName(table)
              .indexName(PromotionDdbSchema.INDEX_USER_SUB_CREATED_AT)
              .keyConditionExpression(PromotionDdbExpressions.keyUserSub())
              .filterExpression(PromotionDdbExpressions.filterNotDeleted())
              .expressionAttributeNames(names)
              .expressionAttributeValues(values)
              .exclusiveStartKey(lastEvaluatedKey)
              .scanIndexForward(false)
              .build();

      // 5) 조회 결과를 Promotion 도메인 목록으로 변환한다.
      QueryResponse response = dynamoDbClient.query(request);
      response.items().stream().map(PromotionItemMapper::toDomain).forEach(promotions::add);

      // 6) 다음 페이지 조회를 위한 LastEvaluatedKey를 갱신한다.
      lastEvaluatedKey = response.lastEvaluatedKey();
    } while (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty());

    // 7) 조회된 내 Promotion 목록을 반환한다.
    return promotions;
  }

  public int countOverlappingRegistrationPeriod(
      PromotionType type, Instant startAt, Instant endAt) {
    validator.requireNonNull("type", type);
    validator.requireNonNull("startAt", startAt);
    validator.requireNonNull("endAt", endAt);

    Map<String, String> names =
        Map.of(
            PromotionDdbExpressions.NAME_STATUS, PromotionDdbSchema.FIELD_STATUS,
            PromotionDdbExpressions.NAME_START_AT, PromotionDdbSchema.FIELD_START_AT,
            PromotionDdbExpressions.NAME_END_AT, PromotionDdbSchema.FIELD_END_AT,
            PromotionDdbExpressions.NAME_TYPE, PromotionDdbSchema.FIELD_TYPE,
            PromotionDdbExpressions.NAME_DELETED_AT, PromotionDdbSchema.FIELD_DELETED_AT);

    int total = 0;
    for (PromotionStatus status : registrationCandidateStatuses()) {
      Map<String, AttributeValue> values =
          Map.of(
              PromotionDdbExpressions.VALUE_STATUS,
              PromotionItemMapper.statusAttr(status),
              PromotionDdbExpressions.VALUE_DISPLAY_AT,
              PromotionItemMapper.instantEpochMillisAttr(endAt),
              PromotionDdbExpressions.VALUE_START_AT,
              PromotionItemMapper.instantEpochMillisAttr(startAt),
              PromotionDdbExpressions.VALUE_TYPE,
              stringAttr(type.getCode()));

      Map<String, AttributeValue> lastEvaluatedKey = null;
      do {
        QueryRequest request =
            QueryRequest.builder()
                .tableName(table)
                .indexName(PromotionDdbSchema.INDEX_STATUS_START_AT)
                .keyConditionExpression(PromotionDdbExpressions.keyStatusAndStartAtLte())
                .filterExpression(PromotionDdbExpressions.filterRegistrationOverlap())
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

  public int countOverlappingRegistrationPeriod(Instant startAt, Instant endAt) {
    return getOverlappingRegistrationPeriods(startAt, endAt).size();
  }

  /** 달력 월과 겹치는 등록 후보 프로모션을 상태별 GSI Query로 한 번씩 읽는다. */
  public List<Promotion> getOverlappingRegistrationPeriods(Instant startAt, Instant endAt) {
    validator.requireNonNull("startAt", startAt);
    validator.requireNonNull("endAt", endAt);

    Map<String, String> names =
        Map.of(
            PromotionDdbExpressions.NAME_STATUS, PromotionDdbSchema.FIELD_STATUS,
            PromotionDdbExpressions.NAME_START_AT, PromotionDdbSchema.FIELD_START_AT,
            PromotionDdbExpressions.NAME_END_AT, PromotionDdbSchema.FIELD_END_AT,
            PromotionDdbExpressions.NAME_DELETED_AT, PromotionDdbSchema.FIELD_DELETED_AT);
    List<Promotion> promotions = new ArrayList<>();

    for (PromotionStatus status : registrationCandidateStatuses()) {
      Map<String, AttributeValue> values =
          Map.of(
              PromotionDdbExpressions.VALUE_STATUS, PromotionItemMapper.statusAttr(status),
              PromotionDdbExpressions.VALUE_DISPLAY_AT,
                  PromotionItemMapper.instantEpochMillisAttr(endAt),
              PromotionDdbExpressions.VALUE_START_AT,
                  PromotionItemMapper.instantEpochMillisAttr(startAt));
      Map<String, AttributeValue> lastEvaluatedKey = null;
      do {
        QueryResponse response =
            dynamoDbClient.query(
                QueryRequest.builder()
                    .tableName(table)
                    .indexName(PromotionDdbSchema.INDEX_STATUS_START_AT)
                    .keyConditionExpression(PromotionDdbExpressions.keyStatusAndStartAtLte())
                    .filterExpression(PromotionDdbExpressions.filterRegistrationOverlapAllTypes())
                    .expressionAttributeNames(names)
                    .expressionAttributeValues(values)
                    .exclusiveStartKey(lastEvaluatedKey)
                    .build());
        response.items().stream().map(PromotionItemMapper::toDomain).forEach(promotions::add);
        lastEvaluatedKey = response.lastEvaluatedKey();
      } while (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty());
    }
    return promotions;
  }

  private static List<PromotionStatus> registrationCandidateStatuses() {
    return List.of(
        PromotionStatus.PAYMENT_PENDING,
        PromotionStatus.DRAFT_SUBMITTED,
        PromotionStatus.FINALS_PENDING,
        PromotionStatus.FINALS_REQUESTER_PENDING,
        PromotionStatus.COMING_SOON,
        PromotionStatus.ACTIVE);
  }

  private List<Promotion> queryScheduleTargets(
      PromotionStatus status, Instant now, boolean endSchedule) {
    Map<String, String> names = new HashMap<>();
    names.put(PromotionDdbExpressions.NAME_STATUS, PromotionDdbSchema.FIELD_STATUS);
    names.put(PromotionDdbExpressions.NAME_START_AT, PromotionDdbSchema.FIELD_START_AT);
    names.put(PromotionDdbExpressions.NAME_END_AT, PromotionDdbSchema.FIELD_END_AT);
    names.put(PromotionDdbExpressions.NAME_DELETED_AT, PromotionDdbSchema.FIELD_DELETED_AT);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(PromotionDdbExpressions.VALUE_STATUS, PromotionItemMapper.statusAttr(status));
    values.put(
        PromotionDdbExpressions.VALUE_DISPLAY_AT, PromotionItemMapper.instantEpochMillisAttr(now));

    List<String> filters = new ArrayList<>();
    filters.add(PromotionDdbExpressions.filterNotDeleted());
    if (endSchedule) {
      filters.add(
          PromotionDdbExpressions.NAME_END_AT + " <= " + PromotionDdbExpressions.VALUE_DISPLAY_AT);
    }

    List<Promotion> promotions = new ArrayList<>();
    Map<String, AttributeValue> lastEvaluatedKey = null;
    do {
      QueryRequest request =
          QueryRequest.builder()
              .tableName(table)
              .indexName(PromotionDdbSchema.INDEX_STATUS_START_AT)
              .keyConditionExpression(PromotionDdbExpressions.keyStatusAndStartAtLte())
              .filterExpression(String.join(" AND ", filters))
              .expressionAttributeNames(names)
              .expressionAttributeValues(values)
              .exclusiveStartKey(lastEvaluatedKey)
              .scanIndexForward(true)
              .build();

      QueryResponse response = dynamoDbClient.query(request);
      response.items().stream().map(PromotionItemMapper::toDomain).forEach(promotions::add);

      lastEvaluatedKey = response.lastEvaluatedKey();
    } while (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty());

    return promotions;
  }

  private List<Promotion> queryRetentionTargets(
      Instant updatedAtUpperBound, Map<String, String> names, String filterExpression) {
    // 1) retention 대상 Promotion 목록을 초기화한다.
    List<Promotion> promotions = new ArrayList<>();

    // 2) 모든 Promotion 상태를 순회하며 retention 대상 후보를 조회한다.
    for (PromotionStatus status : PromotionStatus.values()) {
      Map<String, AttributeValue> values =
          Map.of(
              PromotionDdbExpressions.VALUE_STATUS,
              PromotionItemMapper.statusAttr(status),
              PromotionDdbExpressions.VALUE_UPDATED_AT_CANDIDATE_THRESHOLD,
              PromotionItemMapper.instantEpochMillisAttr(updatedAtUpperBound),
              PromotionDdbExpressions.VALUE_DELETED_AT_THRESHOLD,
              PromotionItemMapper.instantEpochMillisAttr(updatedAtUpperBound));

      Map<String, AttributeValue> lastEvaluatedKey = null;
      do {
        QueryRequest request =
            QueryRequest.builder()
                .tableName(table)
                .indexName(PromotionDdbSchema.INDEX_UPDATED_AT)
                .keyConditionExpression(PromotionDdbExpressions.keyStatusAndUpdatedAtLte())
                .filterExpression(filterExpression)
                .expressionAttributeNames(names)
                .expressionAttributeValues(values)
                .exclusiveStartKey(lastEvaluatedKey)
                .build();

        // 3) 조회 결과를 Promotion 도메인 목록으로 변환한다.
        QueryResponse response = dynamoDbClient.query(request);
        response.items().stream().map(PromotionItemMapper::toDomain).forEach(promotions::add);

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

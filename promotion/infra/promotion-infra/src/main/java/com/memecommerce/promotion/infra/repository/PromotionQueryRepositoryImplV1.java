package com.memecommerce.promotion.infra.repository;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.infra.constants.PromotionDdbConstants;
import com.memecommerce.promotion.infra.mapper.PromotionItemMapper;
import com.memecommerce.promotion.infra.validator.PromotionValidator;
import com.memecommerce.promotion.port.repository.PromotionQueryRepositoryV1;
import com.memecommerce.promotion.port.usecase.query.GetPromotionListQuery;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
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
    this.validator = Objects.requireNonNull(validator, "validator must not be null");
    if (table == null || table.isBlank())
      throw new PromotionCustomException(PromotionExceptionCode.REQUIRED_TABLE);
    if (dynamoDbClient == null)
      throw new PromotionCustomException(PromotionExceptionCode.REQUIRED_DDB_CLIENT);
    this.table = table;
    this.dynamoDbClient = dynamoDbClient;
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
      filters.add(PromotionDdbConstants.NAME_PRODUCT_ID + " = " + PromotionDdbConstants.VALUE_PRODUCT_ID);
    }

    // 7) Promotion 타입 조건이 있으면 필터를 추가한다.
    if (query.getType() != null && !query.getType().isBlank()) {
      names.put(PromotionDdbConstants.NAME_TYPE, PromotionDdbConstants.FIELD_TYPE);
      values.put(PromotionDdbConstants.VALUE_TYPE, stringAttr(query.getType()));
      filters.add(PromotionDdbConstants.NAME_TYPE + " = " + PromotionDdbConstants.VALUE_TYPE);
    }

    // 8) GSI 기반 페이지 조회를 수행한다.
    List<Promotion> promotions = new ArrayList<>();
    Map<String, AttributeValue> lastEvaluatedKey = null;
    do {
      QueryRequest request = QueryRequest.builder()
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
      response.items()
          .stream()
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

  private static AttributeValue stringAttr(String value) {
    // 1) 문자열 값을 DynamoDB AttributeValue로 변환한다.
    return AttributeValue.builder().s(value).build();
  }
}

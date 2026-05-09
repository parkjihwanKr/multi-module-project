package com.memecommerce.promotion.infra.repository;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.infra.constants.PromotionDdbConstants;
import com.memecommerce.promotion.infra.mapper.PromotionItemMapper;
import com.memecommerce.promotion.port.repository.PromotionQueryRepositoryV1;
import com.memecommerce.promotion.port.usecase.query.GetPromotionListQuery;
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

  public PromotionQueryRepositoryImplV1(String table, DynamoDbClient dynamoDbClient) {
    if (table == null || table.isBlank()) {
      throw new PromotionCustomException(PromotionExceptionCode.REQUIRED_TABLE);
    }
    if (dynamoDbClient == null) {
      throw new PromotionCustomException(PromotionExceptionCode.REQUIRED_DDB_CLIENT);
    }
    this.table = table;
    this.dynamoDbClient = dynamoDbClient;
  }

  @Override
  public Optional<Promotion> getById(String id) {
    if (id == null || id.isBlank()) return Optional.empty();

    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
                GetItemRequest.builder()
                    .tableName(table)
                    .key(Map.of(PromotionDdbConstants.FIELD_ID, stringAttr(id)))
                    .build())
            .item();

    if (item == null || item.isEmpty()) return Optional.empty();

    return Optional.of(PromotionItemMapper.toDomain(item));
  }

  @Override
  public List<Promotion> getList(GetPromotionListQuery query) {
    if (query == null) {
      return List.of();
    }

    Map<String, String> names = new HashMap<>();
    Map<String, AttributeValue> values = new HashMap<>();
    List<String> filters = new ArrayList<>();

    names.put(PromotionDdbConstants.NAME_STATUS, PromotionDdbConstants.FIELD_STATUS);
    names.put(PromotionDdbConstants.NAME_START_AT, PromotionDdbConstants.FIELD_START_AT);
    names.put(PromotionDdbConstants.NAME_END_AT, PromotionDdbConstants.FIELD_END_AT);
    names.put(PromotionDdbConstants.NAME_DELETED_AT, PromotionDdbConstants.FIELD_DELETED_AT);

    values.put(PromotionDdbConstants.VALUE_STATUS, PromotionItemMapper.statusAttr(query.getStatus()));
    values.put(
        PromotionDdbConstants.VALUE_DISPLAY_AT,
        PromotionItemMapper.instantEpochMillisAttr(query.getDisplayAt()));

    filters.add(PromotionDdbConstants.NAME_END_AT + " >= " + PromotionDdbConstants.VALUE_DISPLAY_AT);
    filters.add("attribute_not_exists(" + PromotionDdbConstants.NAME_DELETED_AT + ")");

    if (query.getProductId() != null && !query.getProductId().isBlank()) {
      names.put(PromotionDdbConstants.NAME_PRODUCT_ID, PromotionDdbConstants.FIELD_PRODUCT_ID);
      values.put(PromotionDdbConstants.VALUE_PRODUCT_ID, stringAttr(query.getProductId()));
      filters.add(PromotionDdbConstants.NAME_PRODUCT_ID + " = " + PromotionDdbConstants.VALUE_PRODUCT_ID);
    }

    if (query.getType() != null && !query.getType().isBlank()) {
      names.put(PromotionDdbConstants.NAME_TYPE, PromotionDdbConstants.FIELD_TYPE);
      values.put(PromotionDdbConstants.VALUE_TYPE, stringAttr(query.getType()));
      filters.add(PromotionDdbConstants.NAME_TYPE + " = " + PromotionDdbConstants.VALUE_TYPE);
    }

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

      QueryResponse response = dynamoDbClient.query(request);
      response.items()
          .stream()
          .map(PromotionItemMapper::toDomain)
          .forEach(promotions::add);
      lastEvaluatedKey = response.lastEvaluatedKey();
    } while (promotions.size() < query.getSize()
        && lastEvaluatedKey != null
        && !lastEvaluatedKey.isEmpty());

    return promotions.stream()
        .limit(query.getSize())
        .toList();
  }

  private static AttributeValue stringAttr(String value) {
    return AttributeValue.builder().s(value).build();
  }
}

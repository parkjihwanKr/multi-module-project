package com.memecommerce.promotion.infra.repository;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.infra.constants.PromotionDdbConstants;
import com.memecommerce.promotion.infra.mapper.PromotionItemMapper;
import com.memecommerce.promotion.infra.validator.PromotionValidator;
import com.memecommerce.promotion.port.repository.PromotionQueryRepositoryV1;
import com.memecommerce.promotion.port.usecase.query.GetPromotionListQuery;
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
    this.dynamoDbClient
        = PromotionRepositorySupport.requireDynamoDbClient(dynamoDbClient);
  }

  @Override
  public Optional<Promotion> getById(String id) {
    // 1) 議고쉶 ?앸퀎?먮뒗 infra validator?먯꽌 癒쇱? 寃利앺븳??
    validator.validateGetById(id);

    // 2) 湲곕낯 ??湲곕컲?쇰줈 Promotion ?④굔??議고쉶?쒕떎.
    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
                GetItemRequest.builder()
                    .tableName(table)
                    .key(Map.of(PromotionDdbConstants.FIELD_ID, stringAttr(id)))
                    .build())
            .item();

    // 3) 議고쉶 寃곌낵媛 ?놁쑝硫?鍮?Optional??諛섑솚?쒕떎.
    if (item == null || item.isEmpty()) return Optional.empty();

    // 4) DynamoDB Item??Promotion ?꾨찓?몄쑝濡?蹂?섑븳??
    return Optional.of(PromotionItemMapper.toDomain(item));
  }

  @Override
  public List<Promotion> getList(GetPromotionListQuery query) {
    // 1) 紐⑸줉 議고쉶 議곌굔? infra validator?먯꽌 癒쇱? 寃利앺븳??
    validator.validateGetList(query);

    // 2) DynamoDB QueryExpression 援ъ꽦 ?붿냼瑜?珥덇린?뷀븳??
    Map<String, String> names = new HashMap<>();
    Map<String, AttributeValue> values = new HashMap<>();
    List<String> filters = new ArrayList<>();

    // 3) 怨듯넻 議고쉶 ?꾨뱶紐낆쓣 留ㅽ븨?쒕떎.
    names.put(PromotionDdbConstants.NAME_STATUS, PromotionDdbConstants.FIELD_STATUS);
    names.put(PromotionDdbConstants.NAME_START_AT, PromotionDdbConstants.FIELD_START_AT);
    names.put(PromotionDdbConstants.NAME_END_AT, PromotionDdbConstants.FIELD_END_AT);
    names.put(PromotionDdbConstants.NAME_DELETED_AT, PromotionDdbConstants.FIELD_DELETED_AT);

    // 4) ?곹깭? ?몄텧 湲곗? ?쒓컖 議곌굔 媛믪쓣 留ㅽ븨?쒕떎.
    values.put(PromotionDdbConstants.VALUE_STATUS, PromotionItemMapper.statusAttr(query.getStatus()));
    values.put(
        PromotionDdbConstants.VALUE_DISPLAY_AT,
        PromotionItemMapper.instantEpochMillisAttr(query.getDisplayAt()));

    // 5) ?몄텧 媛?ν븳 Promotion留??꾪꽣留곹븳??
    filters.add(PromotionDdbConstants.NAME_END_AT + " >= " + PromotionDdbConstants.VALUE_DISPLAY_AT);
    filters.add("attribute_not_exists(" + PromotionDdbConstants.NAME_DELETED_AT + ")");

    // 6) ?곹뭹 ID 議곌굔???덉쑝硫??꾪꽣瑜?異붽??쒕떎.
    if (query.getProductId() != null && !query.getProductId().isBlank()) {
      names.put(PromotionDdbConstants.NAME_PRODUCT_ID, PromotionDdbConstants.FIELD_PRODUCT_ID);
      values.put(PromotionDdbConstants.VALUE_PRODUCT_ID, stringAttr(query.getProductId()));
      filters.add(PromotionDdbConstants.NAME_PRODUCT_ID + " = " + PromotionDdbConstants.VALUE_PRODUCT_ID);
    }

    // 7) Promotion ???議곌굔???덉쑝硫??꾪꽣瑜?異붽??쒕떎.
    if (query.getType() != null && !query.getType().isBlank()) {
      names.put(PromotionDdbConstants.NAME_TYPE, PromotionDdbConstants.FIELD_TYPE);
      values.put(PromotionDdbConstants.VALUE_TYPE, stringAttr(query.getType()));
      filters.add(PromotionDdbConstants.NAME_TYPE + " = " + PromotionDdbConstants.VALUE_TYPE);
    }

    // 8) GSI 湲곕컲 ?섏씠吏 議고쉶瑜??섑뻾?쒕떎.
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

      // 9) 議고쉶 寃곌낵瑜?Promotion ?꾨찓??紐⑸줉?쇰줈 蹂?섑븳??
      QueryResponse response = dynamoDbClient.query(request);
      response.items()
          .stream()
          .map(PromotionItemMapper::toDomain)
          .forEach(promotions::add);

      // 10) ?ㅼ쓬 ?섏씠吏 議고쉶瑜??꾪븳 LastEvaluatedKey瑜?媛깆떊?쒕떎.
      lastEvaluatedKey = response.lastEvaluatedKey();
    } while (promotions.size() < query.getSize()
        && lastEvaluatedKey != null
        && !lastEvaluatedKey.isEmpty());

    // 11) ?붿껌 ?ш린留뚰겮留??섎씪??諛섑솚?쒕떎.
    return promotions.stream()
        .limit(query.getSize())
        .toList();
  }

  @Override
  public List<Promotion> getSoftDeleteTargets(Instant now) {
    validator.requireNonNull("now", now);

    Instant updatedAtThreshold = now.minus(365, ChronoUnit.DAYS);

    Map<String, String> names =
        Map.of(
            PromotionDdbConstants.NAME_STATUS, PromotionDdbConstants.FIELD_STATUS,
            PromotionDdbConstants.NAME_UPDATED_AT, PromotionDdbConstants.FIELD_UPDATED_AT,
            PromotionDdbConstants.NAME_DELETED_AT, PromotionDdbConstants.FIELD_DELETED_AT);

    return queryRetentionTargets(
        updatedAtThreshold,
        names,
        "attribute_not_exists(" + PromotionDdbConstants.NAME_DELETED_AT + ")");
  }

  @Override
  public List<Promotion> getHardDeleteTargets(Instant now) {
    validator.requireNonNull("now", now);

    Instant deletedAtThreshold = now.minus(180, ChronoUnit.DAYS);

    Map<String, String> names =
        Map.of(
            PromotionDdbConstants.NAME_STATUS, PromotionDdbConstants.FIELD_STATUS,
            PromotionDdbConstants.NAME_UPDATED_AT, PromotionDdbConstants.FIELD_UPDATED_AT,
            PromotionDdbConstants.NAME_DELETED_AT, PromotionDdbConstants.FIELD_DELETED_AT);

    return queryRetentionTargets(
        deletedAtThreshold,
        names,
        PromotionDdbConstants.NAME_DELETED_AT
            + " <= "
            + PromotionDdbConstants.VALUE_DELETED_AT_THRESHOLD);
  }

  private List<Promotion> queryRetentionTargets(
      Instant updatedAtUpperBound,
      Map<String, String> names,
      String filterExpression) {
    List<Promotion> promotions = new ArrayList<>();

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

        QueryResponse response = dynamoDbClient.query(request);
        response.items().stream()
            .map(PromotionItemMapper::toDomain)
            .forEach(promotions::add);

        lastEvaluatedKey = response.lastEvaluatedKey();
      } while (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty());
    }

    return promotions;
  }
  private static AttributeValue stringAttr(String value) {
    // 1) 臾몄옄??媛믪쓣 DynamoDB AttributeValue濡?蹂?섑븳??
    return AttributeValue.builder().s(value).build();
  }
}

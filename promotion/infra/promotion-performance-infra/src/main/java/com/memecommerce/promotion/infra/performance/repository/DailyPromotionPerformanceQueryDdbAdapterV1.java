package com.memecommerce.promotion.infra.performance.repository;

import com.memecommerce.promotion.domain.entity.DailyPromotionPerformance;
import com.memecommerce.promotion.infra.ddb.constants.DailyPromotionPerformanceDdbExpressions;
import com.memecommerce.promotion.infra.ddb.mapper.DailyPromotionPerformanceItemMapper;
import com.memecommerce.promotion.infra.ddb.schema.DailyPromotionPerformanceDdbSchema;
import com.memecommerce.promotion.infra.ddb.support.PromotionRepositorySupport;
import com.memecommerce.promotion.infra.performance.validator.DailyPromotionPerformanceValidator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

public class DailyPromotionPerformanceQueryDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final DailyPromotionPerformanceValidator validator;

  public DailyPromotionPerformanceQueryDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String table, DailyPromotionPerformanceValidator validator) {
    this.dynamoDbClient = PromotionRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = PromotionRepositorySupport.requireTable(table);
    this.validator = validator;
  }

  public Optional<DailyPromotionPerformance> get(String promotionId, String aggregationDate) {
    validator.validateGet(promotionId, aggregationDate);
    Map<String, AttributeValue> item =
        dynamoDbClient
            .getItem(
                GetItemRequest.builder()
                    .tableName(table)
                    .key(
                        Map.of(
                            DailyPromotionPerformanceDdbSchema.FIELD_PROMOTION_ID,
                            AttributeValue.fromS(promotionId),
                            DailyPromotionPerformanceDdbSchema.FIELD_AGGREGATION_DATE,
                            AttributeValue.fromS(aggregationDate)))
                    .build())
            .item();

    if (item == null || item.isEmpty()) {
      return Optional.empty();
    }
    return Optional.of(DailyPromotionPerformanceItemMapper.toDomain(item));
  }

  public Optional<DailyPromotionPerformance> getLatestBefore(
      String promotionId, String aggregationDate) {
    validator.validateLatestBefore(promotionId, aggregationDate);
    QueryResponse response =
        dynamoDbClient.query(
            QueryRequest.builder()
                .tableName(table)
                .keyConditionExpression(
                    DailyPromotionPerformanceDdbExpressions.keyPromotionIdAndDateBefore())
                .expressionAttributeNames(DailyPromotionPerformanceDdbExpressions.keyNames())
                .expressionAttributeValues(
                    Map.of(
                        DailyPromotionPerformanceDdbExpressions.VALUE_PROMOTION_ID,
                        AttributeValue.fromS(promotionId),
                        DailyPromotionPerformanceDdbExpressions.VALUE_DATE,
                        AttributeValue.fromS(aggregationDate)))
                .scanIndexForward(false)
                .limit(1)
                .build());

    if (response.items().isEmpty()) {
      return Optional.empty();
    }
    return Optional.of(DailyPromotionPerformanceItemMapper.toDomain(response.items().get(0)));
  }

  public List<DailyPromotionPerformance> getList(String promotionId) {
    validator.validateGetList(promotionId);
    QueryResponse response =
        dynamoDbClient.query(
            QueryRequest.builder()
                .tableName(table)
                .keyConditionExpression(DailyPromotionPerformanceDdbExpressions.keyPromotionId())
                .expressionAttributeNames(DailyPromotionPerformanceDdbExpressions.promotionIdName())
                .expressionAttributeValues(
                    Map.of(
                        DailyPromotionPerformanceDdbExpressions.VALUE_PROMOTION_ID,
                        AttributeValue.fromS(promotionId)))
                .scanIndexForward(true)
                .build());
    return response.items().stream().map(DailyPromotionPerformanceItemMapper::toDomain).toList();
  }
}

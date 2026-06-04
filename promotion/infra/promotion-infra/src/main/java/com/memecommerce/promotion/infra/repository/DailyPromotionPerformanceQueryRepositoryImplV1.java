package com.memecommerce.promotion.infra.repository;

import com.memecommerce.promotion.domain.entity.DailyPromotionPerformance;
import com.memecommerce.promotion.infra.constants.DailyPromotionPerformanceDdbExpressions;
import com.memecommerce.promotion.infra.mapper.DailyPromotionPerformanceItemMapper;
import com.memecommerce.promotion.infra.validator.DailyPromotionPerformanceValidator;
import com.memecommerce.promotion.port.repository.DailyPromotionPerformanceQueryRepositoryV1;
import java.util.Map;
import java.util.Optional;
import java.util.List;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

public class DailyPromotionPerformanceQueryRepositoryImplV1
    implements DailyPromotionPerformanceQueryRepositoryV1 {
  private final String table;
  private final DynamoDbClient dynamoDbClient;
  private final DailyPromotionPerformanceValidator validator;

  public DailyPromotionPerformanceQueryRepositoryImplV1(
      String table,
      DynamoDbClient dynamoDbClient,
      DailyPromotionPerformanceValidator validator) {
    this.table = PromotionRepositorySupport.requireTable(table);
    this.dynamoDbClient = PromotionRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.validator = validator;
  }

  @Override
  public Optional<DailyPromotionPerformance> getLatestBefore(
      String promotionId,
      String aggregationDate) {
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

  @Override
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
    return response.items().stream()
        .map(DailyPromotionPerformanceItemMapper::toDomain)
        .toList();
  }
}

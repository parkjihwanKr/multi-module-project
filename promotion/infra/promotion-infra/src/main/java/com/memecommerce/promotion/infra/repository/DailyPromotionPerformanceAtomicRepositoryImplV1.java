package com.memecommerce.promotion.infra.repository;

import com.memecommerce.promotion.domain.entity.DailyPromotionPerformance;
import com.memecommerce.promotion.infra.constants.DailyPromotionPerformanceDdbExpressions;
import com.memecommerce.promotion.infra.mapper.DailyPromotionPerformanceItemMapper;
import com.memecommerce.promotion.infra.validator.DailyPromotionPerformanceValidator;
import com.memecommerce.promotion.port.repository.DailyPromotionPerformanceAtomicRepositoryV1;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

public class DailyPromotionPerformanceAtomicRepositoryImplV1
    implements DailyPromotionPerformanceAtomicRepositoryV1 {
  private final String table;
  private final DynamoDbClient dynamoDbClient;
  private final DailyPromotionPerformanceValidator validator;

  public DailyPromotionPerformanceAtomicRepositoryImplV1(
      String table,
      DynamoDbClient dynamoDbClient,
      DailyPromotionPerformanceValidator validator) {
    this.table = PromotionRepositorySupport.requireTable(table);
    this.dynamoDbClient = PromotionRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.validator = validator;
  }

  @Override
  public boolean createIfAbsent(DailyPromotionPerformance performance) {
    validator.validateCreate(performance);
    try {
      dynamoDbClient.putItem(
          PutItemRequest.builder()
              .tableName(table)
              .item(DailyPromotionPerformanceItemMapper.toItem(performance))
              .conditionExpression(DailyPromotionPerformanceDdbExpressions.conditionAbsentKey())
              .expressionAttributeNames(DailyPromotionPerformanceDdbExpressions.keyNames())
              .build());
      return true;
    } catch (ConditionalCheckFailedException exception) {
      return false;
    }
  }
}

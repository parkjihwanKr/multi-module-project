package com.memecommerce.promotion.infra.performance.repository;

import com.memecommerce.promotion.domain.entity.DailyPromotionPerformance;
import com.memecommerce.promotion.infra.ddb.constants.DailyPromotionPerformanceDdbExpressions;
import com.memecommerce.promotion.infra.ddb.mapper.DailyPromotionPerformanceItemMapper;
import com.memecommerce.promotion.infra.performance.validator.DailyPromotionPerformanceValidator;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

public class DailyPromotionPerformanceCommandRepositoryImplV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final DailyPromotionPerformanceValidator validator;

  public DailyPromotionPerformanceCommandRepositoryImplV1(
      DynamoDbClient dynamoDbClient,
      String table, DailyPromotionPerformanceValidator validator) {
    this.dynamoDbClient = dynamoDbClient;
    this.table = table;
    this.validator = validator;
  }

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

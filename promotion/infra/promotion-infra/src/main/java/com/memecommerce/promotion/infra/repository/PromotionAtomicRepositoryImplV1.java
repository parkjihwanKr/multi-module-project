package com.memecommerce.promotion.infra.repository;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.infra.constants.PromotionDdbExpressions;
import com.memecommerce.promotion.infra.constants.PromotionDdbSchema;
import com.memecommerce.promotion.infra.mapper.PromotionItemMapper;
import com.memecommerce.promotion.infra.validator.PromotionValidator;
import com.memecommerce.promotion.port.repository.PromotionAtomicRepositoryV1;
import com.memecommerce.promotion.port.usecase.command.RecordPromotionPerformanceCommand;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class PromotionAtomicRepositoryImplV1 implements PromotionAtomicRepositoryV1 {
  private final String table;
  private final DynamoDbClient dynamoDbClient;
  private final PromotionValidator validator;

  public PromotionAtomicRepositoryImplV1(
      String table, DynamoDbClient dynamoDbClient, PromotionValidator validator) {
    this.table = PromotionRepositorySupport.requireTable(table);
    this.dynamoDbClient = PromotionRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    if (validator == null) {
      throw new PromotionCustomException(PromotionExceptionCode.REQUIRED_FIELDS, "validator");
    }
    this.validator = validator;
  }

  @Override
  public int hardDelete(List<Promotion> hardDeleteTargets) {
    validator.validateHardDeleteTargets(hardDeleteTargets);

    int deletedCount = 0;
    for (Promotion promotion : hardDeleteTargets) {
      DeleteItemRequest request =
          DeleteItemRequest.builder()
              .tableName(table)
              .key(
                  Map.of(
                      PromotionDdbSchema.FIELD_ID,
                      PromotionItemMapper.stringAttr(promotion.getId())))
              .build();

      dynamoDbClient.deleteItem(request);
      deletedCount++;
    }

    return deletedCount;
  }

  @Override
  public Promotion recordStartPerformance(
      RecordPromotionPerformanceCommand command,
      Instant now) {
    return recordPerformance(command, now, true);
  }

  @Override
  public Promotion recordEndPerformance(
      RecordPromotionPerformanceCommand command,
      Instant now) {
    return recordPerformance(command, now, false);
  }

  private Promotion recordPerformance(
      RecordPromotionPerformanceCommand command,
      Instant now,
      boolean start) {
    String viewField =
        start
            ? PromotionDdbSchema.FIELD_BEFORE_PROMOTION_VIEW_COUNT
            : PromotionDdbSchema.FIELD_AFTER_PROMOTION_VIEW_COUNT;
    String orderField =
        start
            ? PromotionDdbSchema.FIELD_BEFORE_PROMOTION_ORDER_COUNT
            : PromotionDdbSchema.FIELD_AFTER_PROMOTION_ORDER_COUNT;
    String capturedAtField =
        start
            ? PromotionDdbSchema.FIELD_PERFORMANCE_STARTED_AT
            : PromotionDdbSchema.FIELD_PERFORMANCE_ENDED_AT;

    Map<String, String> names = new java.util.HashMap<>();
    names.put(PromotionDdbExpressions.NAME_ID, PromotionDdbSchema.FIELD_ID);
    names.put(PromotionDdbExpressions.NAME_STATUS, PromotionDdbSchema.FIELD_STATUS);
    names.put(PromotionDdbExpressions.NAME_VIEW_COUNT, viewField);
    names.put(PromotionDdbExpressions.NAME_ORDER_COUNT, orderField);
    names.put(PromotionDdbExpressions.NAME_CAPTURED_AT, capturedAtField);
    names.put(PromotionDdbExpressions.NAME_UPDATED_AT, PromotionDdbSchema.FIELD_UPDATED_AT);
    if (!start) {
      names.put(
          PromotionDdbExpressions.NAME_PREVIOUS_STATUS,
          PromotionDdbSchema.FIELD_PREVIOUS_STATUS);
    }

    Map<String, AttributeValue> values = new java.util.HashMap<>();
    values.put(
        PromotionDdbExpressions.VALUE_SCHEDULED,
        PromotionItemMapper.statusAttr(PromotionStatus.SCHEDULED));
    values.put(
        PromotionDdbExpressions.VALUE_IN_PROGRESS,
        PromotionItemMapper.statusAttr(PromotionStatus.IN_PROGRESS));
    values.put(
        PromotionDdbExpressions.VALUE_VIEW_COUNT,
        AttributeValue.fromN(Long.toString(command.getViewCount())));
    values.put(
        PromotionDdbExpressions.VALUE_ORDER_COUNT,
        AttributeValue.fromN(Long.toString(command.getOrderCount())));
    values.put(
        PromotionDdbExpressions.VALUE_CAPTURED_AT,
        PromotionItemMapper.instantEpochMillisAttr(now));
    values.put(
        PromotionDdbExpressions.VALUE_UPDATED_AT,
        PromotionItemMapper.instantEpochMillisAttr(now));
    if (!start) {
      values.put(
          PromotionDdbExpressions.VALUE_ENDED,
          PromotionItemMapper.statusAttr(PromotionStatus.ENDED));
    }

    try {
      UpdateItemResponse response =
          dynamoDbClient.updateItem(
              UpdateItemRequest.builder()
                  .tableName(table)
                  .key(Map.of(
                      PromotionDdbSchema.FIELD_ID,
                      PromotionItemMapper.stringAttr(command.getPromotionId())))
                  .updateExpression(PromotionDdbExpressions.updateRecordPerformance(start))
                  .conditionExpression(PromotionDdbExpressions.conditionRecordPerformance(start))
                  .expressionAttributeNames(names)
                  .expressionAttributeValues(values)
                  .returnValues(ReturnValue.ALL_NEW)
                  .build());
      return PromotionItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new PromotionCustomException(PromotionExceptionCode.INVALID_ARGUMENT, capturedAtField);
    }
  }
}

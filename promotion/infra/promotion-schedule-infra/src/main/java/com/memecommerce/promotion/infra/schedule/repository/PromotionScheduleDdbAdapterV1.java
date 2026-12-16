package com.memecommerce.promotion.infra.schedule.repository;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.infra.ddb.constants.PromotionDdbExpressions;
import com.memecommerce.promotion.infra.ddb.mapper.PromotionItemMapper;
import com.memecommerce.promotion.infra.ddb.schema.PromotionDdbSchema;
import com.memecommerce.promotion.infra.ddb.support.PromotionRepositorySupport;
import com.memecommerce.promotion.infra.schedule.mapper.PromotionScheduleTxnRequestMapper;
import com.memecommerce.promotion.infra.schedule.validator.PromotionScheduleValidator;
import com.memecommerce.promotion.port.schedule.usecase.command.RecordPromotionPerformanceCommand;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class PromotionScheduleDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final PromotionScheduleValidator validator;

  public PromotionScheduleDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String table, PromotionScheduleValidator validator) {
    this.dynamoDbClient = PromotionRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = PromotionRepositorySupport.requireTable(table);
    this.validator = validator;
  }

  public int softDelete(List<Promotion> softDeleteTargets, Instant now) {
    validator.validateSoftDeleteTargets(softDeleteTargets);
    validator.requireNonNull(PromotionDdbSchema.FIELD_UPDATED_AT, now);

    int softDeletedCount = 0;
    for (Promotion promotion : softDeleteTargets) {
      softDeleteRetentionTarget(promotion, now);
      softDeletedCount++;
    }
    return softDeletedCount;
  }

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

  private void softDeleteRetentionTarget(Promotion promotion, Instant now) {
    try {
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder()
                      .update(
                          PromotionScheduleTxnRequestMapper.buildSoftDeletePromotionUpdate(
                              table,
                              promotion.getId(),
                              promotion.getUserSub(),
                              promotion.getStatus(),
                              now))
                      .build(),
                  TransactWriteItem.builder()
                      .update(
                          PromotionScheduleTxnRequestMapper
                              .buildPromotionSummaryStatusTransitionUpdate(
                                  table,
                                  promotion.getUserSub(),
                                  promotion.getStatus(),
                                  PromotionStatus.DELETED,
                                  now))
                      .build())
              .build());
    } catch (TransactionCanceledException e) {
      throw new PromotionCustomException(PromotionExceptionCode.NOT_FOUND);
    }
  }

  public Promotion recordStartPerformance(RecordPromotionPerformanceCommand command, Instant now) {
    return recordPerformance(command, now, true);
  }

  public Promotion recordEndPerformance(RecordPromotionPerformanceCommand command, Instant now) {
    return recordPerformance(command, now, false);
  }

  private Promotion recordPerformance(
      RecordPromotionPerformanceCommand command, Instant now, boolean start) {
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
          PromotionDdbExpressions.NAME_PREVIOUS_STATUS, PromotionDdbSchema.FIELD_PREVIOUS_STATUS);
    }

    Map<String, AttributeValue> values = new java.util.HashMap<>();
    values.put(
        PromotionDdbExpressions.VALUE_COMING_SOON,
        PromotionItemMapper.statusAttr(PromotionStatus.COMING_SOON));
    values.put(
        PromotionDdbExpressions.VALUE_ACTIVE,
        PromotionItemMapper.statusAttr(PromotionStatus.ACTIVE));
    values.put(
        PromotionDdbExpressions.VALUE_VIEW_COUNT,
        AttributeValue.fromN(Long.toString(command.getViewCount())));
    values.put(
        PromotionDdbExpressions.VALUE_ORDER_COUNT,
        AttributeValue.fromN(Long.toString(command.getOrderCount())));
    values.put(
        PromotionDdbExpressions.VALUE_CAPTURED_AT, PromotionItemMapper.instantEpochMillisAttr(now));
    values.put(
        PromotionDdbExpressions.VALUE_UPDATED_AT, PromotionItemMapper.instantEpochMillisAttr(now));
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
                  .key(
                      Map.of(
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

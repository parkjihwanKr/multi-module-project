package com.memecommerce.promotion.infra.repository;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.infra.constants.PromotionDdbExpressions;
import com.memecommerce.promotion.infra.constants.PromotionDdbSchema;
import com.memecommerce.promotion.infra.mapper.PatchPromotionItemMapper;
import com.memecommerce.promotion.infra.mapper.PromotionItemMapper;
import com.memecommerce.promotion.infra.validator.PromotionValidator;
import com.memecommerce.promotion.port.repository.PromotionAtomicRepositoryV1;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import com.memecommerce.promotion.port.usecase.command.RecordPromotionPerformanceCommand;
import com.memecommerce.promotion.port.usecase.command.SoftDeleteOrRestorePromotionCommand;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class PromotionAtomicRepositoryImplV1 implements PromotionAtomicRepositoryV1 {
  private final String table;
  private final DynamoDbClient dynamoDbClient;
  private final PromotionValidator validator;

  public PromotionAtomicRepositoryImplV1(
      String table, DynamoDbClient dynamoDbClient, PromotionValidator validator) {
    if (table == null || table.isBlank())
      throw new PromotionCustomException(PromotionExceptionCode.REQUIRED_TABLE);
    if (dynamoDbClient == null)
      throw new PromotionCustomException(PromotionExceptionCode.REQUIRED_DDB_CLIENT);
    if (validator == null)
      throw new PromotionCustomException(PromotionExceptionCode.REQUIRED_FIELDS, "validator");
    this.table = table;
    this.dynamoDbClient = dynamoDbClient;
    this.validator = validator;
  }

  @Override
  public void create(Promotion promotion) {
    // 1) 프로모션 생성 요청값 검증
    validator.validateCreate(promotion);

    // 2) 프로모션 신규 저장 요청 생성
    PutItemRequest request =
        PutItemRequest.builder()
            .tableName(table)
            .item(PromotionItemMapper.toItem(promotion))
            .conditionExpression(PromotionDdbExpressions.conditionAttributeNotExistsId())
            .expressionAttributeNames(
                Map.of(PromotionDdbExpressions.NAME_ID, PromotionDdbSchema.FIELD_ID))
            .build();

    try {
      // 3) 동일 ID가 없을 때만 프로모션 저장
      dynamoDbClient.putItem(request);
    } catch (ConditionalCheckFailedException e) {
      // 4) 조건 실패 시 이미 존재하는 프로모션 예외로 변환
      throw new PromotionCustomException(PromotionExceptionCode.ALREADY_EXISTS);
    }
  }

  @Override
  public Promotion patch(PatchPromotionCommand command, Instant now) {
    // 1) 프로모션 수정 요청값 검증
    validator.validatePatch(command, now);

    // 2) 프로모션 원자적 수정 요청 생성
    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(Map.of(
                PromotionDdbSchema.FIELD_ID, PromotionItemMapper.stringAttr(command.getId())))
            .updateExpression(PatchPromotionItemMapper.updateExpression(command))
            .conditionExpression(conditionExpression(command))
            .expressionAttributeNames(PatchPromotionItemMapper.updateAttributeNames(command))
            .expressionAttributeValues(PatchPromotionItemMapper.updateAttributeValues(command, now))
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    try {
      // 3) 조건을 만족하는 프로모션만 수정하고 변경 후 item 반환
      UpdateItemResponse response = dynamoDbClient.updateItem(request);

      // 4) 변경된 DynamoDB item을 Promotion 도메인으로 변환
      return PromotionItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      // 5) 대상 없음 또는 조건 불일치를 NOT_FOUND 예외로 변환
      throw new PromotionCustomException(PromotionExceptionCode.NOT_FOUND);
    }
  }

  @Override
  public void softDelete(SoftDeleteOrRestorePromotionCommand command, Instant now) {
    // 1) 프로모션 soft delete 요청값 검증
    validator.validateSoftDelete(command, now);

    // 2) 삭제되지 않은 프로모션만 soft delete하는 원자적 수정 요청 생성
    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(Map.of(
                PromotionDdbSchema.FIELD_ID, PromotionItemMapper.stringAttr(command.getId())))
            .updateExpression(softDeleteUpdateExpression())
            .conditionExpression(softDeleteConditionExpression())
            .expressionAttributeNames(softDeleteAttributeNames())
            .expressionAttributeValues(softDeleteAttributeValues(command, now))
            .build();

    try {
      // 3) deletedAt이 없는 프로모션에만 deletedAt/updatedAt 반영
      dynamoDbClient.updateItem(request);
    } catch (ConditionalCheckFailedException e) {
      // 4) 대상 없음 또는 이미 삭제된 경우 NOT_FOUND 예외로 변환
      throw new PromotionCustomException(PromotionExceptionCode.NOT_FOUND);
    }
  }

  @Override
  public void restore(SoftDeleteOrRestorePromotionCommand command, Instant now) {
    // 1) 프로모션 restore 요청값 검증
    validator.validateRestore(command, now);

    // 2) 삭제된 프로모션만 restore하는 원자적 수정 요청 생성
    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(Map.of(
                PromotionDdbSchema.FIELD_ID, PromotionItemMapper.stringAttr(command.getId())))
            .updateExpression(restoreUpdateExpression())
            .conditionExpression(restoreConditionExpression())
            .expressionAttributeNames(restoreAttributeNames())
            .expressionAttributeValues(restoreAttributeValues(command, now))
            .build();

    try {
      // 3) deletedAt이 있는 프로모션에만 deletedAt 제거 및 updatedAt 반영
      dynamoDbClient.updateItem(request);
    } catch (ConditionalCheckFailedException e) {
      // 4) 대상 없음 또는 삭제되지 않은 경우 NOT_FOUND 예외로 변환
      throw new PromotionCustomException(PromotionExceptionCode.NOT_FOUND);
    }
  }

  @Override
  public int softDelete(List<Promotion> softDeleteTargets, Instant now) {
    validator.validateSoftDeleteTargets(softDeleteTargets);
    validator.requireNonNull(PromotionDdbSchema.FIELD_UPDATED_AT, now);

    int softDeletedCount = 0;
    for (Promotion promotion : softDeleteTargets) {
      UpdateItemRequest request =
          UpdateItemRequest.builder()
              .tableName(table)
              .key(
                  Map.of(
                      PromotionDdbSchema.FIELD_ID,
                      PromotionItemMapper.stringAttr(promotion.getId())))
              .updateExpression(retentionSoftDeleteUpdateExpression())
              .conditionExpression(retentionSoftDeleteConditionExpression())
              .expressionAttributeNames(retentionSoftDeleteAttributeNames())
              .expressionAttributeValues(retentionSoftDeleteAttributeValues(now))
              .build();

      dynamoDbClient.updateItem(request);
      softDeletedCount++;
    }

    return softDeletedCount;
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
      names.put(PromotionDdbExpressions.NAME_PREVIOUS_STATUS, PromotionDdbSchema.FIELD_PREVIOUS_STATUS);
    }

    Map<String, AttributeValue> values = new java.util.HashMap<>();
    values.put(PromotionDdbExpressions.VALUE_ACTIVE, PromotionItemMapper.statusAttr(PromotionStatus.ACTIVE));
    values.put(PromotionDdbExpressions.VALUE_VIEW_COUNT, AttributeValue.fromN(Long.toString(command.getViewCount())));
    values.put(PromotionDdbExpressions.VALUE_ORDER_COUNT, AttributeValue.fromN(Long.toString(command.getOrderCount())));
    values.put(PromotionDdbExpressions.VALUE_CAPTURED_AT, PromotionItemMapper.instantEpochMillisAttr(now));
    values.put(PromotionDdbExpressions.VALUE_UPDATED_AT, PromotionItemMapper.instantEpochMillisAttr(now));
    if (!start) {
      values.put(PromotionDdbExpressions.VALUE_ENDED, PromotionItemMapper.statusAttr(PromotionStatus.ENDED));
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
                  .conditionExpression(PromotionDdbExpressions.conditionRecordPerformance())
                  .expressionAttributeNames(names)
                  .expressionAttributeValues(values)
                  .returnValues(ReturnValue.ALL_NEW)
                  .build());
      return PromotionItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new PromotionCustomException(PromotionExceptionCode.INVALID_ARGUMENT, capturedAtField);
    }
  }

  private String conditionExpression(PatchPromotionCommand command) {
    // 1) 기대 상태가 있으면 사용자와 현재 상태를 함께 검증
    if (command.getExpectedStatus() != null)
      return PromotionDdbExpressions.conditionExistsIdAndMatchUserSubAndStatus();

    // 2) 기대 상태가 없으면 사용자 소유 여부만 검증
    return PromotionDdbExpressions.conditionExistsIdAndMatchUserSub();
  }

  private String softDeleteUpdateExpression() {
    // 1) soft delete 시 updatedAt과 deletedAt을 함께 갱신
    return PromotionDdbExpressions.updateSoftDelete();
  }

  private String retentionSoftDeleteUpdateExpression() {
    return PromotionDdbExpressions.updateRetentionSoftDelete();
  }

  private String restoreUpdateExpression() {
    // 1) restore 시 updatedAt을 갱신하고 deletedAt을 제거
    return PromotionDdbExpressions.updateRestore();
  }

  private String softDeleteConditionExpression() {
    // 1) 존재하고 요청자 소유이며 아직 삭제되지 않은 프로모션만 삭제 허용
    return PromotionDdbExpressions.conditionExistsIdAndMatchUserSubAndNotDeleted();
  }

  private String retentionSoftDeleteConditionExpression() {
    return PromotionDdbExpressions.conditionExistsIdAndNotDeleted();
  }

  private String restoreConditionExpression() {
    // 1) 존재하고 요청자 소유이며 삭제된 프로모션만 복원 허용
    return PromotionDdbExpressions.conditionExistsIdAndMatchUserSubAndDeleted();
  }

  private Map<String, String> softDeleteAttributeNames() {
    // 1) soft delete update/condition expression에 사용할 attribute name 매핑
    return Map.of(
        PromotionDdbExpressions.NAME_ID, PromotionDdbSchema.FIELD_ID,
        PromotionDdbExpressions.NAME_USER_SUB, PromotionDdbSchema.FIELD_USER_SUB,
        PromotionDdbExpressions.NAME_UPDATED_AT, PromotionDdbSchema.FIELD_UPDATED_AT,
        PromotionDdbExpressions.NAME_DELETED_AT, PromotionDdbSchema.FIELD_DELETED_AT);
  }

  private Map<String, AttributeValue> softDeleteAttributeValues(
      SoftDeleteOrRestorePromotionCommand command, Instant now) {
    // 1) soft delete update/condition expression에 사용할 attribute value 매핑
    return Map.of(
        PromotionDdbExpressions.VALUE_USER_SUB, PromotionItemMapper.stringAttr(command.getSub()),
        PromotionDdbExpressions.VALUE_UPDATED_AT, PromotionItemMapper.stringAttr(now.toString()),
        PromotionDdbExpressions.VALUE_DELETED_AT, PromotionItemMapper.stringAttr(now.toString()));
  }

  private Map<String, String> retentionSoftDeleteAttributeNames() {
    return Map.of(
        PromotionDdbExpressions.NAME_ID, PromotionDdbSchema.FIELD_ID,
        PromotionDdbExpressions.NAME_STATUS, PromotionDdbSchema.FIELD_STATUS,
        PromotionDdbExpressions.NAME_UPDATED_AT, PromotionDdbSchema.FIELD_UPDATED_AT,
        PromotionDdbExpressions.NAME_DELETED_AT, PromotionDdbSchema.FIELD_DELETED_AT);
  }

  private Map<String, AttributeValue> retentionSoftDeleteAttributeValues(Instant now) {
    return Map.of(
        PromotionDdbExpressions.VALUE_STATUS, PromotionItemMapper.statusAttr(PromotionStatus.DELETED),
        PromotionDdbExpressions.VALUE_UPDATED_AT, PromotionItemMapper.instantEpochMillisAttr(now),
        PromotionDdbExpressions.VALUE_DELETED_AT, PromotionItemMapper.instantEpochMillisAttr(now));
  }

  private Map<String, String> restoreAttributeNames() {
    // 1) restore update/condition expression에 사용할 attribute name 매핑
    return Map.of(
        PromotionDdbExpressions.NAME_ID, PromotionDdbSchema.FIELD_ID,
        PromotionDdbExpressions.NAME_USER_SUB, PromotionDdbSchema.FIELD_USER_SUB,
        PromotionDdbExpressions.NAME_UPDATED_AT, PromotionDdbSchema.FIELD_UPDATED_AT,
        PromotionDdbExpressions.NAME_DELETED_AT, PromotionDdbSchema.FIELD_DELETED_AT);
  }

  private Map<String, AttributeValue> restoreAttributeValues(
      SoftDeleteOrRestorePromotionCommand command, Instant now) {
    // 1) restore update/condition expression에 사용할 attribute value 매핑
    return Map.of(
        PromotionDdbExpressions.VALUE_USER_SUB, PromotionItemMapper.stringAttr(command.getSub()),
        PromotionDdbExpressions.VALUE_UPDATED_AT, PromotionItemMapper.stringAttr(now.toString()));
  }
}

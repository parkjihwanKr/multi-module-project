package com.memecommerce.promotion.infra.repository;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.infra.constants.PromotionDdbSchema;
import com.memecommerce.promotion.infra.mapper.PromotionItemMapper;
import com.memecommerce.promotion.infra.mapper.PromotionTxnRequestMapper;
import com.memecommerce.promotion.infra.validator.PromotionValidator;
import com.memecommerce.promotion.port.repository.PromotionTxnRepositoryV1;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import com.memecommerce.promotion.port.usecase.command.SoftDeleteOrRestorePromotionCommand;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

public class PromotionTxnRepositoryImplV1 implements PromotionTxnRepositoryV1 {

  private final String table;
  private final DynamoDbClient dynamoDbClient;
  private final PromotionValidator validator;

  public PromotionTxnRepositoryImplV1(
      String table, DynamoDbClient dynamoDbClient, PromotionValidator validator) {
    this.table = PromotionRepositorySupport.requireTable(table);
    this.dynamoDbClient = PromotionRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.validator = Objects.requireNonNull(validator);
  }

  @Override
  public void create(Promotion promotion) {
    // 1) 프로모션 생성 요청 검증
    validator.validateCreate(promotion);

    try {
      // 2) Promotion row와 userSub Summary row를 하나의 트랜잭션으로 저장
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder()
                      .put(PromotionTxnRequestMapper.buildCreatePromotionPut(table, promotion))
                      .build(),
                  TransactWriteItem.builder()
                      .update(PromotionTxnRequestMapper.buildCreatePromotionSummaryUpdate(
                          table,
                          promotion.getUserSub(),
                          promotion.getStatus(),
                          promotion.getCreatedAt()))
                      .build())
              .build());
    } catch (TransactionCanceledException e) {
      throw new PromotionCustomException(PromotionExceptionCode.ALREADY_EXISTS);
    }
  }

  @Override
  public Promotion patch(PatchPromotionCommand command, Instant now) {
    // 1) 프로모션 수정 요청 검증
    validator.validatePatch(command, now);

    PromotionStatus fromStatus = resolvePatchFromStatus(command);

    List<TransactWriteItem> txItems = new ArrayList<>();
    txItems.add(
        TransactWriteItem.builder()
            .update(PromotionTxnRequestMapper.buildPatchPromotionUpdate(
                table,
                command,
                now,
                fromStatus))
            .build());

    if (command.getStatus() != null) {
      txItems.add(
          TransactWriteItem.builder()
              .update(PromotionTxnRequestMapper.buildPromotionSummaryStatusTransitionUpdate(
                  table,
                  command.getSub(),
                  fromStatus,
                  command.getStatus(),
                  now))
              .build());
    } else {
      txItems.add(
          TransactWriteItem.builder()
              .update(PromotionTxnRequestMapper.buildTouchPromotionSummaryUpdate(
                  table,
                  command.getSub(),
                  now))
              .build());
    }

    try {
      // 2) Promotion row와 Summary row 변경을 하나의 트랜잭션으로 처리
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(txItems)
              .build());

      return PromotionItemMapper.toDomain(readPromotionItem(command.getId()));
    } catch (TransactionCanceledException e) {
      throw new PromotionCustomException(PromotionExceptionCode.NOT_FOUND);
    }
  }

  @Override
  public void softDelete(SoftDeleteOrRestorePromotionCommand command, Instant now) {
    // 1) 프로모션 soft delete 요청 검증
    validator.validateSoftDelete(command, now);

    Map<String, AttributeValue> item = readPromotionItem(command.getId());
    PromotionStatus fromStatus = statusValue(item, PromotionDdbSchema.FIELD_STATUS);

    try {
      // 2) Promotion row 상태 변경과 Summary row 카운터 전이를 하나의 트랜잭션으로 처리
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder()
                      .update(PromotionTxnRequestMapper.buildSoftDeletePromotionUpdate(
                          table,
                          command.getId(),
                          command.getSub(),
                          fromStatus,
                          now))
                      .build(),
                  TransactWriteItem.builder()
                      .update(PromotionTxnRequestMapper.buildPromotionSummaryStatusTransitionUpdate(
                          table,
                          command.getSub(),
                          fromStatus,
                          PromotionStatus.DELETED,
                          now))
                      .build())
              .build());
    } catch (TransactionCanceledException e) {
      throw new PromotionCustomException(PromotionExceptionCode.NOT_FOUND);
    }
  }

  @Override
  public void restore(SoftDeleteOrRestorePromotionCommand command, Instant now) {
    // 1) 프로모션 restore 요청 검증
    validator.validateRestore(command, now);

    Map<String, AttributeValue> item = readPromotionItem(command.getId());
    PromotionStatus currentStatus = statusValue(item, PromotionDdbSchema.FIELD_STATUS);
    PromotionStatus previousStatus = statusValue(item, PromotionDdbSchema.FIELD_PREVIOUS_STATUS);
    PromotionStatus targetStatus =
        currentStatus == PromotionStatus.DELETED && previousStatus != null
            ? previousStatus
            : currentStatus;
    PromotionStatus fromSummaryStatus =
        currentStatus == PromotionStatus.DELETED ? PromotionStatus.DELETED : null;

    List<TransactWriteItem> txItems = new ArrayList<>();
    txItems.add(
        TransactWriteItem.builder()
            .update(PromotionTxnRequestMapper.buildRestorePromotionUpdate(
                table,
                command.getId(),
                command.getSub(),
                currentStatus,
                targetStatus,
                now))
            .build());
    txItems.add(
        TransactWriteItem.builder()
            .update(fromSummaryStatus == null
                ? PromotionTxnRequestMapper.buildTouchPromotionSummaryUpdate(
                    table,
                    command.getSub(),
                    now)
                : PromotionTxnRequestMapper.buildPromotionSummaryStatusTransitionUpdate(
                    table,
                    command.getSub(),
                    fromSummaryStatus,
                    targetStatus,
                    now))
            .build());

    try {
      // 2) Promotion row 복원과 Summary row 변경을 하나의 트랜잭션으로 처리
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(txItems)
              .build());
    } catch (TransactionCanceledException e) {
      throw new PromotionCustomException(PromotionExceptionCode.NOT_FOUND);
    }
  }

  @Override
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

  private void softDeleteRetentionTarget(Promotion promotion, Instant now) {
    try {
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder()
                      .update(PromotionTxnRequestMapper.buildSoftDeletePromotionUpdate(
                          table,
                          promotion.getId(),
                          promotion.getUserSub(),
                          promotion.getStatus(),
                          now))
                      .build(),
                  TransactWriteItem.builder()
                      .update(PromotionTxnRequestMapper.buildPromotionSummaryStatusTransitionUpdate(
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

  private PromotionStatus resolvePatchFromStatus(PatchPromotionCommand command) {
    if (command.getStatus() == null) {
      return null;
    }
    if (command.getPreviousStatus() != null) {
      return command.getPreviousStatus();
    }
    if (command.getExpectedStatus() != null) {
      return command.getExpectedStatus();
    }
    return statusValue(readPromotionItem(command.getId()), PromotionDdbSchema.FIELD_STATUS);
  }

  private Map<String, AttributeValue> readPromotionItem(String id) {
    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
                GetItemRequest.builder()
                    .tableName(table)
                    .key(Map.of(PromotionDdbSchema.FIELD_ID, AttributeValue.fromS(id)))
                    .consistentRead(true)
                    .build())
            .item();

    if (item == null || item.isEmpty()) {
      throw new PromotionCustomException(PromotionExceptionCode.NOT_FOUND);
    }
    return item;
  }

  private static PromotionStatus statusValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue value = item.get(fieldName);
    return value == null ? null : PromotionStatus.from(value.s());
  }
}

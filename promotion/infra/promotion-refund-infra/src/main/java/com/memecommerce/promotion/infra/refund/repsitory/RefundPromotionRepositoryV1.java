package com.memecommerce.promotion.infra.refund.repsitory;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.infra.ddb.mapper.PromotionItemMapper;
import com.memecommerce.promotion.infra.ddb.schema.PromotionDdbSchema;
import com.memecommerce.promotion.infra.ddb.support.PromotionRepositorySupport;
import com.memecommerce.promotion.infra.refund.mapper.RefundPromotionTxnRequestMapper;
import com.memecommerce.promotion.infra.refund.validator.RefundPromotionValidator;
import com.memecommerce.promotion.port.refund.usecase.command.PatchPromotionCommand;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

public class RefundPromotionRepositoryV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final RefundPromotionValidator validator;

  public RefundPromotionRepositoryV1(DynamoDbClient dynamoDbClient, String table,
      RefundPromotionValidator validator) {
    this.dynamoDbClient = PromotionRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = PromotionRepositorySupport.requireTable(table);
    this.validator = validator;
  }

  public Promotion refund(PatchPromotionCommand command, Instant now) {
    // 1) 프로모션 수정 요청 검증
    validator.validatePatch(command, now);

    PromotionStatus fromStatus = resolvePatchFromStatus(command);

    List<TransactWriteItem> txItems = new ArrayList<>();
    txItems.add(
        TransactWriteItem.builder()
            .update(RefundPromotionTxnRequestMapper.buildPatchPromotionUpdate(
                table,
                command,
                now,
                fromStatus))
            .build());

    if (command.getStatus() != null) {
      txItems.add(
          TransactWriteItem.builder()
              .update(RefundPromotionTxnRequestMapper.buildPromotionSummaryStatusTransitionUpdate(
                  table,
                  command.getSub(),
                  fromStatus,
                  command.getStatus(),
                  now))
              .build());
    } else {
      txItems.add(
          TransactWriteItem.builder()
              .update(RefundPromotionTxnRequestMapper.buildTouchPromotionSummaryUpdate(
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

  private static PromotionStatus statusValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue value = item.get(fieldName);
    return value == null ? null : PromotionStatus.from(value.s());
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

}

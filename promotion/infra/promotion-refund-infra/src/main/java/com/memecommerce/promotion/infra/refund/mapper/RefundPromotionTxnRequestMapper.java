package com.memecommerce.promotion.infra.refund.mapper;

import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.entity.PromotionSummary;
import com.memecommerce.promotion.infra.ddb.constants.PromotionDdbExpressions;
import com.memecommerce.promotion.infra.ddb.mapper.PromotionItemMapper;
import com.memecommerce.promotion.infra.ddb.schema.PromotionDdbSchema;
import com.memecommerce.promotion.port.refund.usecase.command.PatchPromotionCommand;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Update;

public class RefundPromotionTxnRequestMapper {
  private RefundPromotionTxnRequestMapper(){}
  public static Update buildPatchPromotionUpdate(
      String table,
      PatchPromotionCommand command,
      Instant now,
      PromotionStatus fromStatus) {
    Map<String, String> names = new HashMap<>(
        RefundPromotionItemMapper.updateAttributeNames(command));
    Map<String, AttributeValue> values = new HashMap<>(
        RefundPromotionItemMapper.updateAttributeValues(command, now));

    boolean shouldMatchStatus = command.getExpectedStatus() != null || fromStatus != null;
    if (shouldMatchStatus && !values.containsKey(PromotionDdbExpressions.VALUE_EXPECTED_STATUS)) {
      values.put(
          PromotionDdbExpressions.VALUE_EXPECTED_STATUS,
          PromotionItemMapper.statusAttr(fromStatus));
    }
    if (shouldMatchStatus) {
      names.put(PromotionDdbExpressions.NAME_STATUS, PromotionDdbSchema.FIELD_STATUS);
    }

    return Update.builder()
        .tableName(table)
        .key(Map.of(
            PromotionDdbSchema.FIELD_ID,
            PromotionItemMapper.stringAttr(command.getId())))
        .updateExpression(RefundPromotionItemMapper.updateExpression(command))
        .conditionExpression(shouldMatchStatus
            ? PromotionDdbExpressions.conditionExistsIdAndMatchUserSubAndStatus()
            : PromotionDdbExpressions.conditionExistsIdAndMatchUserSub())
        .expressionAttributeNames(names)
        .expressionAttributeValues(values)
        .build();
  }

  public static Update buildPromotionSummaryStatusTransitionUpdate(
      String table,
      String userSub,
      PromotionStatus fromStatus,
      PromotionStatus toStatus,
      Instant now) {
    if (fromStatus == toStatus) {
      return buildTouchPromotionSummaryUpdate(table, userSub, now);
    }

    String fromStatusCountName = statusCountAttributeName(fromStatus);
    String toStatusCountName = statusCountAttributeName(toStatus);

    return Update.builder()
        .tableName(table)
        .key(Map.of(
            PromotionDdbSchema.FIELD_ID,
            AttributeValue.fromS(PromotionSummary.idOf(userSub))))
        .updateExpression(PromotionDdbExpressions.updatePromotionSummaryStatusTransition(
            fromStatusCountName != null,
            toStatusCountName != null))
        .expressionAttributeNames(PromotionDdbExpressions.namesForPromotionSummaryStatusTransition(
            fromStatusCountName,
            toStatusCountName))
        .expressionAttributeValues(Map.of(
            PromotionDdbExpressions.VALUE_UPDATED_AT, epochMillis(now),
            PromotionDdbExpressions.VALUE_ZERO, AttributeValue.fromN("0"),
            PromotionDdbExpressions.VALUE_ONE, AttributeValue.fromN("1")))
        .build();
  }

  public static Update buildTouchPromotionSummaryUpdate(
      String table,
      String userSub,
      Instant now) {
    return Update.builder()
        .tableName(table)
        .key(Map.of(
            PromotionDdbSchema.FIELD_ID,
            AttributeValue.fromS(PromotionSummary.idOf(userSub))))
        .updateExpression(PromotionDdbExpressions.updateTouchPromotionSummary())
        .expressionAttributeNames(PromotionDdbExpressions.namesForPromotionSummaryTouch())
        .expressionAttributeValues(Map.of(
            PromotionDdbExpressions.VALUE_UPDATED_AT,
            epochMillis(now)))
        .build();
  }

  private static AttributeValue epochMillis(Instant now) {
    return AttributeValue.fromN(Long.toString(now.toEpochMilli()));
  }

  private static String statusCountAttributeName(PromotionStatus status) {
    if (status == null) {
      return null;
    }
    return switch (status) {
      case PAYMENT_PENDING -> PromotionDdbSchema.FIELD_PAYMENT_PENDING_COUNT;
      case DRAFT_SUBMITTED -> PromotionDdbSchema.FIELD_DRAFT_SUBMITTED_COUNT;
      case SCHEDULED -> PromotionDdbSchema.FIELD_SCHEDULED_COUNT;
      case IN_PROGRESS -> PromotionDdbSchema.FIELD_IN_PROGRESS_COUNT;
      case ENDED -> PromotionDdbSchema.FIELD_ENDED_COUNT;
      case DRAFT_REJECTED -> PromotionDdbSchema.FIELD_DRAFT_REJECTED_COUNT;
      case DELETED -> PromotionDdbSchema.FIELD_DELETED_COUNT;
    };
  }
}

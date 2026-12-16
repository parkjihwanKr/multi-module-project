package com.memecommerce.promotion.infra.schedule.mapper;

import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.entity.PromotionSummary;
import com.memecommerce.promotion.infra.ddb.constants.PromotionDdbExpressions;
import com.memecommerce.promotion.infra.ddb.mapper.PromotionItemMapper;
import com.memecommerce.promotion.infra.ddb.schema.PromotionDdbSchema;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Update;

public class PromotionScheduleTxnRequestMapper {
  public static Update buildSoftDeletePromotionUpdate(
      String table,
      String id,
      String userSub,
      PromotionStatus fromStatus,
      Instant now) {
    return Update.builder()
        .tableName(table)
        .key(Map.of(PromotionDdbSchema.FIELD_ID, PromotionItemMapper.stringAttr(id)))
        .updateExpression("SET "
            + PromotionDdbExpressions.NAME_PREVIOUS_STATUS + " = "
            + PromotionDdbExpressions.NAME_STATUS + ", "
            + PromotionDdbExpressions.NAME_STATUS + " = "
            + PromotionDdbExpressions.VALUE_STATUS + ", "
            + PromotionDdbExpressions.NAME_UPDATED_AT + " = "
            + PromotionDdbExpressions.VALUE_UPDATED_AT + ", "
            + PromotionDdbExpressions.NAME_DELETED_AT + " = "
            + PromotionDdbExpressions.VALUE_DELETED_AT)
        .conditionExpression(
            PromotionDdbExpressions.conditionExistsIdAndMatchUserSubAndStatus()
                + " AND attribute_not_exists(" + PromotionDdbExpressions.NAME_DELETED_AT + ")")
        .expressionAttributeNames(Map.of(
            PromotionDdbExpressions.NAME_ID, PromotionDdbSchema.FIELD_ID,
            PromotionDdbExpressions.NAME_USER_SUB, PromotionDdbSchema.FIELD_USER_SUB,
            PromotionDdbExpressions.NAME_STATUS, PromotionDdbSchema.FIELD_STATUS,
            PromotionDdbExpressions.NAME_PREVIOUS_STATUS, PromotionDdbSchema.FIELD_PREVIOUS_STATUS,
            PromotionDdbExpressions.NAME_UPDATED_AT, PromotionDdbSchema.FIELD_UPDATED_AT,
            PromotionDdbExpressions.NAME_DELETED_AT, PromotionDdbSchema.FIELD_DELETED_AT))
        .expressionAttributeValues(Map.of(
            PromotionDdbExpressions.VALUE_USER_SUB, PromotionItemMapper.stringAttr(userSub),
            PromotionDdbExpressions.VALUE_EXPECTED_STATUS, PromotionItemMapper.statusAttr(fromStatus),
            PromotionDdbExpressions.VALUE_STATUS, PromotionItemMapper.statusAttr(PromotionStatus.DELETED),
            PromotionDdbExpressions.VALUE_UPDATED_AT, PromotionItemMapper.instantEpochMillisAttr(now),
            PromotionDdbExpressions.VALUE_DELETED_AT, PromotionItemMapper.instantEpochMillisAttr(now)))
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
      case PAYMENT_PENDING, PAYMENT_COMPLETE -> PromotionDdbSchema.FIELD_PAYMENT_PENDING_COUNT;
      case DRAFT_SUBMITTED -> PromotionDdbSchema.FIELD_DRAFT_SUBMITTED_COUNT;
      case FINALS_PENDING, FINALS_REQUESTER_PENDING, REQUESTER_APPROVED, FINALS_REQUESTER_REJECTED,
          FINALS_ADMIN_REJECTED, IMAGE_SUBMITTED -> null;
      case COMING_SOON -> PromotionDdbSchema.FIELD_COMING_SOON_COUNT;
      case ACTIVE -> PromotionDdbSchema.FIELD_ACTIVE_COUNT;
      case CANCELLED -> null;
      case ENDED -> PromotionDdbSchema.FIELD_ENDED_COUNT;
      case DRAFT_REJECTED -> PromotionDdbSchema.FIELD_DRAFT_REJECTED_COUNT;
      case DELETED -> PromotionDdbSchema.FIELD_DELETED_COUNT;
    };
  }
}

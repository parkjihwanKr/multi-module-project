package com.memecommerce.promotion.infra.mapper;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.entity.PromotionSummary;
import com.memecommerce.promotion.infra.constants.PromotionDdbExpressions;
import com.memecommerce.promotion.infra.constants.PromotionDdbSchema;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.Update;

public final class PromotionTxnRequestMapper {
  private PromotionTxnRequestMapper() {}

  public static Put buildCreatePromotionPut(String table, Promotion promotion) {
    return Put.builder()
        .tableName(table)
        .item(PromotionItemMapper.toItem(promotion))
        .conditionExpression(PromotionDdbExpressions.conditionAttributeNotExistsId())
        .expressionAttributeNames(Map.of(
            PromotionDdbExpressions.NAME_ID,
            PromotionDdbSchema.FIELD_ID))
        .build();
  }

  public static Update buildPatchPromotionUpdate(
      String table,
      PatchPromotionCommand command,
      Instant now,
      PromotionStatus fromStatus) {
    Map<String, String> names = new HashMap<>(
        PatchPromotionItemMapper.updateAttributeNames(command));
    Map<String, AttributeValue> values = new HashMap<>(
        PatchPromotionItemMapper.updateAttributeValues(command, now));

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
        .updateExpression(PatchPromotionItemMapper.updateExpression(command))
        .conditionExpression(shouldMatchStatus
            ? PromotionDdbExpressions.conditionExistsIdAndMatchUserSubAndStatus()
            : PromotionDdbExpressions.conditionExistsIdAndMatchUserSub())
        .expressionAttributeNames(names)
        .expressionAttributeValues(values)
        .build();
  }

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

  public static Update buildRestorePromotionUpdate(
      String table,
      String id,
      String userSub,
      PromotionStatus currentStatus,
      PromotionStatus targetStatus,
      Instant now) {
    return Update.builder()
        .tableName(table)
        .key(Map.of(PromotionDdbSchema.FIELD_ID, PromotionItemMapper.stringAttr(id)))
        .updateExpression("SET "
            + PromotionDdbExpressions.NAME_STATUS + " = "
            + PromotionDdbExpressions.VALUE_STATUS + ", "
            + PromotionDdbExpressions.NAME_UPDATED_AT + " = "
            + PromotionDdbExpressions.VALUE_UPDATED_AT
            + " REMOVE " + PromotionDdbExpressions.NAME_DELETED_AT + ", "
            + PromotionDdbExpressions.NAME_PREVIOUS_STATUS)
        .conditionExpression(
            PromotionDdbExpressions.conditionExistsIdAndMatchUserSubAndStatus()
                + " AND attribute_exists(" + PromotionDdbExpressions.NAME_DELETED_AT + ")")
        .expressionAttributeNames(Map.of(
            PromotionDdbExpressions.NAME_ID, PromotionDdbSchema.FIELD_ID,
            PromotionDdbExpressions.NAME_USER_SUB, PromotionDdbSchema.FIELD_USER_SUB,
            PromotionDdbExpressions.NAME_STATUS, PromotionDdbSchema.FIELD_STATUS,
            PromotionDdbExpressions.NAME_PREVIOUS_STATUS, PromotionDdbSchema.FIELD_PREVIOUS_STATUS,
            PromotionDdbExpressions.NAME_UPDATED_AT, PromotionDdbSchema.FIELD_UPDATED_AT,
            PromotionDdbExpressions.NAME_DELETED_AT, PromotionDdbSchema.FIELD_DELETED_AT))
        .expressionAttributeValues(Map.of(
            PromotionDdbExpressions.VALUE_USER_SUB, PromotionItemMapper.stringAttr(userSub),
            PromotionDdbExpressions.VALUE_EXPECTED_STATUS, PromotionItemMapper.statusAttr(currentStatus),
            PromotionDdbExpressions.VALUE_STATUS, PromotionItemMapper.statusAttr(targetStatus),
            PromotionDdbExpressions.VALUE_UPDATED_AT, PromotionItemMapper.instantEpochMillisAttr(now)))
        .build();
  }

  public static Update buildCreatePromotionSummaryUpdate(
      String table,
      String userSub,
      PromotionStatus status,
      Instant now) {
    String statusCountName = statusCountAttributeName(status);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(PromotionDdbExpressions.VALUE_USER_SUB, AttributeValue.fromS(userSub));
    values.put(PromotionDdbExpressions.VALUE_CREATED_AT, epochMillis(now));
    values.put(PromotionDdbExpressions.VALUE_UPDATED_AT, epochMillis(now));
    values.put(PromotionDdbExpressions.VALUE_ZERO, AttributeValue.fromN("0"));
    values.put(PromotionDdbExpressions.VALUE_ONE, AttributeValue.fromN("1"));

    return Update.builder()
        .tableName(table)
        .key(Map.of(
            PromotionDdbSchema.FIELD_ID,
            AttributeValue.fromS(PromotionSummary.idOf(userSub))))
        .updateExpression(PromotionDdbExpressions.updateCreatePromotionSummary(
            statusCountName != null))
        .expressionAttributeNames(PromotionDdbExpressions.namesForPromotionSummaryFields(
            statusCountName))
        .expressionAttributeValues(values)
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

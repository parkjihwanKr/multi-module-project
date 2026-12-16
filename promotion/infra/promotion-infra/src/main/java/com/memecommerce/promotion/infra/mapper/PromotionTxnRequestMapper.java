package com.memecommerce.promotion.infra.mapper;

import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.entity.PromotionSummary;
import com.memecommerce.promotion.infra.ddb.constants.PromotionDdbExpressions;
import com.memecommerce.promotion.infra.ddb.mapper.PromotionItemMapper;
import com.memecommerce.promotion.infra.ddb.schema.PromotionDdbSchema;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Update;

public final class PromotionTxnRequestMapper {
  private PromotionTxnRequestMapper() {}

  public static Update buildPatchPromotionUpdate(
      String table,
      PatchPromotionCommand command,
      Instant now,
      PromotionStatus fromStatus) {
    Map<String, String> names = new HashMap<>(
        PatchPromotionItemMapper.updateAttributeNames(command));
    Map<String, AttributeValue> values = new HashMap<>(
        PatchPromotionItemMapper.updateAttributeValues(command, now));

    boolean isDraftPatch = command.isDraftPatchOnly();
    boolean shouldMatchStatus = isDraftPatch || command.getExpectedStatus() != null || fromStatus != null;
    if (isDraftPatch) {
      values.put(
          PromotionDdbExpressions.VALUE_DRAFT_SUBMITTED,
          PromotionItemMapper.statusAttr(PromotionStatus.DRAFT_SUBMITTED));
      values.put(
          PromotionDdbExpressions.VALUE_DRAFT_REJECTED,
          PromotionItemMapper.statusAttr(PromotionStatus.DRAFT_REJECTED));
      values.put(
          PromotionDdbExpressions.VALUE_FINALS_REQUESTER_REJECTED,
          PromotionItemMapper.statusAttr(PromotionStatus.FINALS_REQUESTER_REJECTED));
      values.put(
          PromotionDdbExpressions.VALUE_FINALS_ADMIN_REJECTED,
          PromotionItemMapper.statusAttr(PromotionStatus.FINALS_ADMIN_REJECTED));
    } else if (shouldMatchStatus && !values.containsKey(PromotionDdbExpressions.VALUE_EXPECTED_STATUS)) {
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
        .conditionExpression(isDraftPatch
            ? PromotionDdbExpressions.conditionExistsIdAndMatchUserSubAndPatchableDraftStatus()
            : shouldMatchStatus
            ? PromotionDdbExpressions.conditionExistsIdAndMatchUserSubAndStatus()
            : PromotionDdbExpressions.conditionExistsIdAndMatchUserSub())
        .expressionAttributeNames(names)
        .expressionAttributeValues(values)
        .build();
  }

  public static Update approveImages(Update update, Map<String, AttributeValue> stored, Instant now) {
    Map<String, String> names = new HashMap<>(update.expressionAttributeNames());
    Map<String, AttributeValue> values = new HashMap<>(update.expressionAttributeValues());
    String expression = update.updateExpression();
    for (String field : java.util.List.of(PromotionDdbSchema.FIELD_IMAGE_REF,
        PromotionDdbSchema.FIELD_MOBILE_IMAGE_REF)) {
      AttributeValue ref = stored.get(field);
      if (ref == null || !ref.hasM()) continue;
      Map<String, AttributeValue> approved = new HashMap<>(ref.m());
      approved.put("status", AttributeValue.fromS("APPROVED"));
      approved.put("updatedAt", PromotionItemMapper.instantEpochMillisAttr(now));
      names.put("#" + field, field);
      values.put(":" + field, AttributeValue.fromM(approved));
      expression += ", #" + field + " = :" + field;
    }
    return update.toBuilder().updateExpression(expression).expressionAttributeNames(names)
        .expressionAttributeValues(values).build();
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
    boolean hasFromStatusCount = fromStatusCountName != null;
    boolean hasToStatusCount = toStatusCountName != null;
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(PromotionDdbExpressions.VALUE_UPDATED_AT, epochMillis(now));
    if (hasFromStatusCount || hasToStatusCount) {
      values.put(PromotionDdbExpressions.VALUE_ZERO, AttributeValue.fromN("0"));
      values.put(PromotionDdbExpressions.VALUE_ONE, AttributeValue.fromN("1"));
    }

    return Update.builder()
        .tableName(table)
        .key(Map.of(
            PromotionDdbSchema.FIELD_ID,
            AttributeValue.fromS(PromotionSummary.idOf(userSub))))
        .updateExpression(PromotionDdbExpressions.updatePromotionSummaryStatusTransition(
            hasFromStatusCount,
            hasToStatusCount))
        .expressionAttributeNames(PromotionDdbExpressions.namesForPromotionSummaryStatusTransition(
            fromStatusCountName,
            toStatusCountName))
        .expressionAttributeValues(values)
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

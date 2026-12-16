package com.memecommerce.promotion.infra.mapper;

import com.memecommerce.promotion.infra.ddb.constants.PromotionDdbExpressions;
import com.memecommerce.promotion.infra.ddb.mapper.PromotionItemMapper;
import com.memecommerce.promotion.infra.ddb.schema.PromotionDdbSchema;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class PatchPromotionItemMapper {
  private PatchPromotionItemMapper() {}

  public static String updateExpression(PatchPromotionCommand command) {
    return PromotionDdbExpressions.UPDATE_SET_PREFIX
        + String.join(", ", updateAssignments(command));
  }

  public static Map<String, String> updateAttributeNames(PatchPromotionCommand command) {
    Map<String, String> names = new HashMap<>();
    names.put(PromotionDdbExpressions.NAME_ID, PromotionDdbSchema.FIELD_ID);
    names.put(PromotionDdbExpressions.NAME_USER_SUB, PromotionDdbSchema.FIELD_USER_SUB);
    putName(names, PromotionDdbExpressions.NAME_STATUS, PromotionDdbSchema.FIELD_STATUS, command.getStatus());
    putName(
        names,
        PromotionDdbExpressions.NAME_STATUS,
        PromotionDdbSchema.FIELD_STATUS,
        command.getExpectedStatus());
    putName(
        names,
        PromotionDdbExpressions.NAME_PREVIOUS_STATUS,
        PromotionDdbSchema.FIELD_PREVIOUS_STATUS,
        command.getPreviousStatus());
    putName(names, PromotionDdbExpressions.NAME_TITLE, PromotionDdbSchema.FIELD_TITLE, command.getTitle());
    putName(
        names,
        PromotionDdbExpressions.NAME_DESCRIPTION,
        PromotionDdbSchema.FIELD_DESCRIPTION,
        command.getDescription());
    putName(
        names,
        PromotionDdbExpressions.NAME_PROMOTION_FEE,
        PromotionDdbSchema.FIELD_PROMOTION_FEE,
        command.getPromotionFee());
    putName(names, PromotionDdbExpressions.NAME_START_AT, PromotionDdbSchema.FIELD_START_AT, command.getStartAt());
    putName(names, PromotionDdbExpressions.NAME_END_AT, PromotionDdbSchema.FIELD_END_AT, command.getEndAt());
    putName(
        names,
        PromotionDdbExpressions.NAME_CANCEL_REASON,
        PromotionDdbSchema.FIELD_CANCEL_REASON,
        command.getCancelReason());
    putName(
        names,
        PromotionDdbExpressions.NAME_REJECT_REASON,
        PromotionDdbSchema.FIELD_REJECT_REASON,
        command.getRejectReason());
    putName(
        names,
        PromotionDdbExpressions.NAME_REJECT_REASON_DETAIL,
        PromotionDdbSchema.FIELD_REJECT_REASON_DETAIL,
        command.getRejectReasonDetail());
    names.put(PromotionDdbExpressions.NAME_UPDATED_AT, PromotionDdbSchema.FIELD_UPDATED_AT);
    return names;
  }

  public static Map<String, AttributeValue> updateAttributeValues(
      PatchPromotionCommand command,
      Instant now
  ) {
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(PromotionDdbExpressions.VALUE_USER_SUB, PromotionItemMapper.stringAttr(command.getSub()));
    putValue(values, PromotionDdbExpressions.VALUE_STATUS, PromotionItemMapper.statusAttr(command.getStatus()));
    putValue(
        values,
        PromotionDdbExpressions.VALUE_EXPECTED_STATUS,
        PromotionItemMapper.statusAttr(command.getExpectedStatus()));
    putValue(
        values,
        PromotionDdbExpressions.VALUE_PREVIOUS_STATUS,
        PromotionItemMapper.statusAttr(command.getPreviousStatus()));
    putValue(values, PromotionDdbExpressions.VALUE_TITLE, PromotionItemMapper.stringAttr(command.getTitle()));
    putValue(
        values,
        PromotionDdbExpressions.VALUE_DESCRIPTION,
        PromotionItemMapper.stringAttr(command.getDescription()));
    putValue(
        values,
        PromotionDdbExpressions.VALUE_PROMOTION_FEE,
        PromotionItemMapper.decimalAttr(command.getPromotionFee()));
    putValue(
        values,
        PromotionDdbExpressions.VALUE_START_AT,
        PromotionItemMapper.instantEpochMillisAttr(command.getStartAt()));
    putValue(
        values,
        PromotionDdbExpressions.VALUE_END_AT,
        PromotionItemMapper.instantEpochMillisAttr(command.getEndAt()));
    if (command.getCancelReason() != null) {
      putValue(
          values,
          PromotionDdbExpressions.VALUE_CANCEL_REASON,
          PromotionItemMapper.stringAttr(command.getCancelReason().getCode()));
    }
    if (command.getRejectReason() != null) {
      putValue(
          values,
          PromotionDdbExpressions.VALUE_REJECT_REASON,
          PromotionItemMapper.stringAttr(command.getRejectReason().getCode()));
    }
    putValue(
        values,
        PromotionDdbExpressions.VALUE_REJECT_REASON_DETAIL,
        PromotionItemMapper.stringAttr(command.getRejectReasonDetail()));
    values.put(PromotionDdbExpressions.VALUE_UPDATED_AT, PromotionItemMapper.instantEpochMillisAttr(now));
    return values;
  }

  private static List<String> updateAssignments(PatchPromotionCommand command) {
    List<String> updates = new ArrayList<>();
    putAssignment(updates, PromotionDdbExpressions.NAME_STATUS, PromotionDdbExpressions.VALUE_STATUS, command.getStatus());
    putAssignment(
        updates,
        PromotionDdbExpressions.NAME_PREVIOUS_STATUS,
        PromotionDdbExpressions.VALUE_PREVIOUS_STATUS,
        command.getPreviousStatus());
    putAssignment(updates, PromotionDdbExpressions.NAME_TITLE, PromotionDdbExpressions.VALUE_TITLE, command.getTitle());
    putAssignment(
        updates,
        PromotionDdbExpressions.NAME_DESCRIPTION,
        PromotionDdbExpressions.VALUE_DESCRIPTION,
        command.getDescription());
    putAssignment(
        updates,
        PromotionDdbExpressions.NAME_PROMOTION_FEE,
        PromotionDdbExpressions.VALUE_PROMOTION_FEE,
        command.getPromotionFee());
    putAssignment(
        updates,
        PromotionDdbExpressions.NAME_START_AT,
        PromotionDdbExpressions.VALUE_START_AT,
        command.getStartAt());
    putAssignment(
        updates,
        PromotionDdbExpressions.NAME_END_AT,
        PromotionDdbExpressions.VALUE_END_AT,
        command.getEndAt());
    putAssignment(
        updates,
        PromotionDdbExpressions.NAME_CANCEL_REASON,
        PromotionDdbExpressions.VALUE_CANCEL_REASON,
        command.getCancelReason());
    putAssignment(
        updates,
        PromotionDdbExpressions.NAME_REJECT_REASON,
        PromotionDdbExpressions.VALUE_REJECT_REASON,
        command.getRejectReason());
    putAssignment(
        updates,
        PromotionDdbExpressions.NAME_REJECT_REASON_DETAIL,
        PromotionDdbExpressions.VALUE_REJECT_REASON_DETAIL,
        command.getRejectReasonDetail());
    updates.add(PromotionDdbExpressions.NAME_UPDATED_AT
        + PromotionDdbExpressions.UPDATE_ASSIGN
        + PromotionDdbExpressions.VALUE_UPDATED_AT);
    return updates;
  }

  private static void putName(
      Map<String, String> names,
      String nameKey,
      String fieldName,
      Object value
  ) {
    if (value != null) {
      names.put(nameKey, fieldName);
    }
  }

  private static void putValue(
      Map<String, AttributeValue> values,
      String valueKey,
      AttributeValue value
  ) {
    if (value != null) {
      values.put(valueKey, value);
    }
  }

  private static void putAssignment(
      List<String> updates,
      String nameKey,
      String valueKey,
      Object value
  ) {
    if (value != null) {
      updates.add(nameKey + PromotionDdbExpressions.UPDATE_ASSIGN + valueKey);
    }
  }
}

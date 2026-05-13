package com.memecommerce.promotion.infra.mapper;

import com.memecommerce.promotion.infra.constants.PromotionDdbConstants;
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
    return PromotionDdbConstants.UPDATE_SET_PREFIX
        + String.join(", ", updateAssignments(command));
  }

  public static Map<String, String> updateAttributeNames(PatchPromotionCommand command) {
    Map<String, String> names = new HashMap<>();
    names.put(PromotionDdbConstants.NAME_ID, PromotionDdbConstants.FIELD_ID);
    names.put(PromotionDdbConstants.NAME_USER_SUB, PromotionDdbConstants.FIELD_USER_SUB);
    putName(names, PromotionDdbConstants.NAME_STATUS, PromotionDdbConstants.FIELD_STATUS, command.getStatus());
    putName(
        names,
        PromotionDdbConstants.NAME_STATUS,
        PromotionDdbConstants.FIELD_STATUS,
        command.getExpectedStatus());
    putName(
        names,
        PromotionDdbConstants.NAME_PREVIOUS_STATUS,
        PromotionDdbConstants.FIELD_PREVIOUS_STATUS,
        command.getPreviousStatus());
    putName(names, PromotionDdbConstants.NAME_TITLE, PromotionDdbConstants.FIELD_TITLE, command.getTitle());
    putName(
        names,
        PromotionDdbConstants.NAME_DESCRIPTION,
        PromotionDdbConstants.FIELD_DESCRIPTION,
        command.getDescription());
    putName(
        names,
        PromotionDdbConstants.NAME_PROMOTION_FEE,
        PromotionDdbConstants.FIELD_PROMOTION_FEE,
        command.getPromotionFee());
    putName(names, PromotionDdbConstants.NAME_START_AT, PromotionDdbConstants.FIELD_START_AT, command.getStartAt());
    putName(names, PromotionDdbConstants.NAME_END_AT, PromotionDdbConstants.FIELD_END_AT, command.getEndAt());
    putName(
        names,
        PromotionDdbConstants.NAME_CANCEL_REASON,
        PromotionDdbConstants.FIELD_CANCEL_REASON,
        command.getCancelReason());
    names.put(PromotionDdbConstants.NAME_UPDATED_AT, PromotionDdbConstants.FIELD_UPDATED_AT);
    return names;
  }

  public static Map<String, AttributeValue> updateAttributeValues(
      PatchPromotionCommand command,
      Instant now
  ) {
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(PromotionDdbConstants.VALUE_USER_SUB, PromotionItemMapper.stringAttr(command.getSub()));
    putValue(values, PromotionDdbConstants.VALUE_STATUS, PromotionItemMapper.statusAttr(command.getStatus()));
    putValue(
        values,
        PromotionDdbConstants.VALUE_EXPECTED_STATUS,
        PromotionItemMapper.statusAttr(command.getExpectedStatus()));
    putValue(
        values,
        PromotionDdbConstants.VALUE_PREVIOUS_STATUS,
        PromotionItemMapper.statusAttr(command.getPreviousStatus()));
    putValue(values, PromotionDdbConstants.VALUE_TITLE, PromotionItemMapper.stringAttr(command.getTitle()));
    putValue(
        values,
        PromotionDdbConstants.VALUE_DESCRIPTION,
        PromotionItemMapper.stringAttr(command.getDescription()));
    putValue(
        values,
        PromotionDdbConstants.VALUE_PROMOTION_FEE,
        PromotionItemMapper.decimalAttr(command.getPromotionFee()));
    putValue(
        values,
        PromotionDdbConstants.VALUE_START_AT,
        PromotionItemMapper.instantEpochMillisAttr(command.getStartAt()));
    putValue(
        values,
        PromotionDdbConstants.VALUE_END_AT,
        PromotionItemMapper.instantEpochMillisAttr(command.getEndAt()));
    if (command.getCancelReason() != null) {
      putValue(
          values,
          PromotionDdbConstants.VALUE_CANCEL_REASON,
          PromotionItemMapper.stringAttr(command.getCancelReason().getCode()));
    }
    values.put(PromotionDdbConstants.VALUE_UPDATED_AT, PromotionItemMapper.instantEpochMillisAttr(now));
    return values;
  }

  private static List<String> updateAssignments(PatchPromotionCommand command) {
    List<String> updates = new ArrayList<>();
    putAssignment(updates, PromotionDdbConstants.NAME_STATUS, PromotionDdbConstants.VALUE_STATUS, command.getStatus());
    putAssignment(
        updates,
        PromotionDdbConstants.NAME_PREVIOUS_STATUS,
        PromotionDdbConstants.VALUE_PREVIOUS_STATUS,
        command.getPreviousStatus());
    putAssignment(updates, PromotionDdbConstants.NAME_TITLE, PromotionDdbConstants.VALUE_TITLE, command.getTitle());
    putAssignment(
        updates,
        PromotionDdbConstants.NAME_DESCRIPTION,
        PromotionDdbConstants.VALUE_DESCRIPTION,
        command.getDescription());
    putAssignment(
        updates,
        PromotionDdbConstants.NAME_PROMOTION_FEE,
        PromotionDdbConstants.VALUE_PROMOTION_FEE,
        command.getPromotionFee());
    putAssignment(
        updates,
        PromotionDdbConstants.NAME_START_AT,
        PromotionDdbConstants.VALUE_START_AT,
        command.getStartAt());
    putAssignment(
        updates,
        PromotionDdbConstants.NAME_END_AT,
        PromotionDdbConstants.VALUE_END_AT,
        command.getEndAt());
    putAssignment(
        updates,
        PromotionDdbConstants.NAME_CANCEL_REASON,
        PromotionDdbConstants.VALUE_CANCEL_REASON,
        command.getCancelReason());
    updates.add(PromotionDdbConstants.NAME_UPDATED_AT
        + PromotionDdbConstants.UPDATE_ASSIGN
        + PromotionDdbConstants.VALUE_UPDATED_AT);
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
      updates.add(nameKey + PromotionDdbConstants.UPDATE_ASSIGN + valueKey);
    }
  }
}

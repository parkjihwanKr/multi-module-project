package com.memecommerce.promotion.infra.ddb.constants;

import com.memecommerce.promotion.infra.ddb.schema.PromotionDdbSchema;
import java.util.LinkedHashMap;
import java.util.Map;

public final class PromotionDdbExpressions {
  private PromotionDdbExpressions() {}

  public static final String NAME_ID = PromotionDdbTokens.NAME_ID;
  public static final String NAME_TARGET_ID = PromotionDdbTokens.NAME_TARGET_ID;
  public static final String NAME_TARGET_NAME = PromotionDdbTokens.NAME_TARGET_NAME;
  public static final String NAME_TARGET_STATUS = PromotionDdbTokens.NAME_TARGET_STATUS;
  public static final String NAME_TARGET_SALE_START_AT = PromotionDdbTokens.NAME_TARGET_SALE_START_AT;
  public static final String NAME_TARGET_SALE_END_AT = PromotionDdbTokens.NAME_TARGET_SALE_END_AT;
  public static final String NAME_USER_SUB = PromotionDdbTokens.NAME_USER_SUB;
  public static final String NAME_OWNER_NICKNAME = PromotionDdbTokens.NAME_OWNER_NICKNAME;
  public static final String NAME_TYPE = PromotionDdbTokens.NAME_TYPE;
  public static final String NAME_STATUS = PromotionDdbTokens.NAME_STATUS;
  public static final String NAME_PREVIOUS_STATUS = PromotionDdbTokens.NAME_PREVIOUS_STATUS;
  public static final String NAME_TITLE = PromotionDdbTokens.NAME_TITLE;
  public static final String NAME_DESCRIPTION = PromotionDdbTokens.NAME_DESCRIPTION;
  public static final String NAME_PROMOTION_FEE = PromotionDdbTokens.NAME_PROMOTION_FEE;
  public static final String NAME_START_AT = PromotionDdbTokens.NAME_START_AT;
  public static final String NAME_END_AT = PromotionDdbTokens.NAME_END_AT;
  public static final String NAME_CANCEL_REASON = PromotionDdbTokens.NAME_CANCEL_REASON;
  public static final String NAME_REJECT_REASON = PromotionDdbTokens.NAME_REJECT_REASON;
  public static final String NAME_REJECT_REASON_DETAIL = PromotionDdbTokens.NAME_REJECT_REASON_DETAIL;
  public static final String NAME_REFUND_REASON = PromotionDdbTokens.NAME_REFUND_REASON;
  public static final String NAME_IMAGE_REF = PromotionDdbTokens.NAME_IMAGE_REF;
  public static final String NAME_UPDATED_AT = PromotionDdbTokens.NAME_UPDATED_AT;
  public static final String NAME_DELETED_AT = PromotionDdbTokens.NAME_DELETED_AT;
  public static final String NAME_VIEW_COUNT = PromotionDdbTokens.NAME_VIEW_COUNT;
  public static final String NAME_ORDER_COUNT = PromotionDdbTokens.NAME_ORDER_COUNT;
  public static final String NAME_CAPTURED_AT = PromotionDdbTokens.NAME_CAPTURED_AT;
  public static final String NAME_TOTAL_COUNT = PromotionDdbTokens.NAME_TOTAL_COUNT;
  public static final String NAME_STATUS_COUNT = PromotionDdbTokens.NAME_STATUS_COUNT;
  public static final String NAME_FROM_STATUS_COUNT = PromotionDdbTokens.NAME_FROM_STATUS_COUNT;
  public static final String NAME_TO_STATUS_COUNT = PromotionDdbTokens.NAME_TO_STATUS_COUNT;
  public static final String NAME_CREATED_AT = PromotionDdbTokens.NAME_CREATED_AT;

  public static final String VALUE_TARGET_ID = PromotionDdbTokens.VALUE_TARGET_ID;
  public static final String VALUE_TARGET_NAME = PromotionDdbTokens.VALUE_TARGET_NAME;
  public static final String VALUE_TARGET_STATUS = PromotionDdbTokens.VALUE_TARGET_STATUS;
  public static final String VALUE_TARGET_SALE_START_AT = PromotionDdbTokens.VALUE_TARGET_SALE_START_AT;
  public static final String VALUE_TARGET_SALE_END_AT = PromotionDdbTokens.VALUE_TARGET_SALE_END_AT;
  public static final String VALUE_USER_SUB = PromotionDdbTokens.VALUE_USER_SUB;
  public static final String VALUE_OWNER_NICKNAME = PromotionDdbTokens.VALUE_OWNER_NICKNAME;
  public static final String VALUE_TYPE = PromotionDdbTokens.VALUE_TYPE;
  public static final String VALUE_STATUS = PromotionDdbTokens.VALUE_STATUS;
  public static final String VALUE_EXPECTED_STATUS = PromotionDdbTokens.VALUE_EXPECTED_STATUS;
  public static final String VALUE_DRAFT_SUBMITTED = PromotionDdbTokens.VALUE_DRAFT_SUBMITTED;
  public static final String VALUE_DRAFT_REJECTED = PromotionDdbTokens.VALUE_DRAFT_REJECTED;
  public static final String VALUE_FINALS_PENDING = PromotionDdbTokens.VALUE_FINALS_PENDING;
  public static final String VALUE_FINALS_REQUESTER_PENDING =
      PromotionDdbTokens.VALUE_FINALS_REQUESTER_PENDING;
  public static final String VALUE_FINALS_REQUESTER_REJECTED =
      PromotionDdbTokens.VALUE_FINALS_REQUESTER_REJECTED;
  public static final String VALUE_FINALS_ADMIN_REJECTED =
      PromotionDdbTokens.VALUE_FINALS_ADMIN_REJECTED;
  public static final String VALUE_PREVIOUS_STATUS = PromotionDdbTokens.VALUE_PREVIOUS_STATUS;
  public static final String VALUE_TITLE = PromotionDdbTokens.VALUE_TITLE;
  public static final String VALUE_DESCRIPTION = PromotionDdbTokens.VALUE_DESCRIPTION;
  public static final String VALUE_PROMOTION_FEE = PromotionDdbTokens.VALUE_PROMOTION_FEE;
  public static final String VALUE_START_AT = PromotionDdbTokens.VALUE_START_AT;
  public static final String VALUE_END_AT = PromotionDdbTokens.VALUE_END_AT;
  public static final String VALUE_CANCEL_REASON = PromotionDdbTokens.VALUE_CANCEL_REASON;
  public static final String VALUE_REJECT_REASON = PromotionDdbTokens.VALUE_REJECT_REASON;
  public static final String VALUE_REJECT_REASON_DETAIL = PromotionDdbTokens.VALUE_REJECT_REASON_DETAIL;
  public static final String VALUE_REFUND_REASON = PromotionDdbTokens.VALUE_REFUND_REASON;
  public static final String VALUE_IMAGE_REF = PromotionDdbTokens.VALUE_IMAGE_REF;
  public static final String VALUE_UPDATED_AT = PromotionDdbTokens.VALUE_UPDATED_AT;
  public static final String VALUE_DELETED_AT = PromotionDdbTokens.VALUE_DELETED_AT;
  public static final String VALUE_DISPLAY_AT = PromotionDdbTokens.VALUE_DISPLAY_AT;
  public static final String VALUE_UPDATED_AT_THRESHOLD = PromotionDdbTokens.VALUE_UPDATED_AT_THRESHOLD;
  public static final String VALUE_DELETED_AT_THRESHOLD = PromotionDdbTokens.VALUE_DELETED_AT_THRESHOLD;
  public static final String VALUE_UPDATED_AT_CANDIDATE_THRESHOLD =
      PromotionDdbTokens.VALUE_UPDATED_AT_CANDIDATE_THRESHOLD;
  public static final String VALUE_COMING_SOON = PromotionDdbTokens.VALUE_COMING_SOON;
  public static final String VALUE_ACTIVE = PromotionDdbTokens.VALUE_ACTIVE;
  public static final String VALUE_ENDED = PromotionDdbTokens.VALUE_ENDED;
  public static final String VALUE_VIEW_COUNT = PromotionDdbTokens.VALUE_VIEW_COUNT;
  public static final String VALUE_ORDER_COUNT = PromotionDdbTokens.VALUE_ORDER_COUNT;
  public static final String VALUE_CAPTURED_AT = PromotionDdbTokens.VALUE_CAPTURED_AT;
  public static final String VALUE_CREATED_AT = PromotionDdbTokens.VALUE_CREATED_AT;
  public static final String VALUE_ZERO = PromotionDdbTokens.VALUE_ZERO;
  public static final String VALUE_ONE = PromotionDdbTokens.VALUE_ONE;

  public static final String UPDATE_SET_PREFIX = "SET ";
  public static final String UPDATE_ASSIGN = " = ";

  public static String conditionAttributeNotExistsId() {
    return "attribute_not_exists(" + NAME_ID + ")";
  }

  public static String conditionExistsIdAndMatchUserSub() {
    return "attribute_exists(" + NAME_ID + ") AND " + NAME_USER_SUB + " = " + VALUE_USER_SUB;
  }

  public static String conditionExistsIdAndMatchUserSubAndStatus() {
    return conditionExistsIdAndMatchUserSub() + " AND " + NAME_STATUS + " = " + VALUE_EXPECTED_STATUS;
  }

  public static String conditionExistsIdAndMatchUserSubAndPatchableDraftStatus() {
    return conditionExistsIdAndMatchUserSub() + " AND ("
        + NAME_STATUS + " = " + VALUE_DRAFT_SUBMITTED + " OR "
        + NAME_STATUS + " = " + VALUE_DRAFT_REJECTED + " OR "
        + NAME_STATUS + " = " + VALUE_FINALS_REQUESTER_REJECTED + " OR "
        + NAME_STATUS + " = " + VALUE_FINALS_ADMIN_REJECTED + ")";
  }

  public static String conditionExistsIdAndMatchDraftSubmittedStatus() {
    return "attribute_exists(" + NAME_ID + ") AND " + NAME_STATUS + " = "
        + VALUE_DRAFT_SUBMITTED;
  }

  public static String conditionExistsIdAndMatchFinalsPendingStatus() {
    return "attribute_exists(" + NAME_ID + ") AND " + NAME_STATUS + " = "
        + VALUE_FINALS_PENDING;
  }

  public static String conditionExistsIdAndMatchUserSubAndNotDeleted() {
    return conditionExistsIdAndMatchUserSub() + " AND attribute_not_exists(" + NAME_DELETED_AT + ")";
  }

  public static String conditionExistsIdAndMatchUserSubAndDeleted() {
    return conditionExistsIdAndMatchUserSub() + " AND attribute_exists(" + NAME_DELETED_AT + ")";
  }

  public static String conditionExistsIdAndNotDeleted() {
    return "attribute_exists(" + NAME_ID + ") AND attribute_not_exists(" + NAME_DELETED_AT + ")";
  }

  public static String conditionRecordPerformance(boolean start) {
    return "attribute_exists(" + NAME_ID + ") AND " + NAME_STATUS + " = "
        + (start ? VALUE_COMING_SOON : VALUE_ACTIVE)
        + " AND attribute_not_exists(" + NAME_CAPTURED_AT + ")";
  }

  public static String keyStatusAndStartAtLte() {
    return NAME_STATUS + " = " + VALUE_STATUS + " AND " + NAME_START_AT + " <= " + VALUE_DISPLAY_AT;
  }

  public static String keyStatus() {
    return NAME_STATUS + " = " + VALUE_STATUS;
  }

  public static String keyStatusAndUpdatedAtLte() {
    return NAME_STATUS + " = " + VALUE_STATUS + " AND " + NAME_UPDATED_AT + " <= "
        + VALUE_UPDATED_AT_CANDIDATE_THRESHOLD;
  }

  public static String keyUserSub() {
    return NAME_USER_SUB + " = " + VALUE_USER_SUB;
  }

  public static String filterNotDeleted() {
    return "attribute_not_exists(" + NAME_DELETED_AT + ")";
  }

  public static String filterStatusExists() {
    return "attribute_exists(" + NAME_STATUS + ")";
  }

  public static String filterEndAtGteDisplayAt() {
    return NAME_END_AT + " >= " + VALUE_DISPLAY_AT;
  }

  public static String filterTargetIdEquals() {
    return NAME_TARGET_ID + " = " + VALUE_TARGET_ID;
  }

  public static String filterTypeEquals() {
    return NAME_TYPE + " = " + VALUE_TYPE;
  }

  public static String filterRegistrationOverlap() {
    return NAME_END_AT + " >= " + VALUE_START_AT + " AND " + filterTypeEquals()
        + " AND " + filterNotDeleted();
  }

  public static String filterRegistrationOverlapAllTypes() {
    return NAME_END_AT + " >= " + VALUE_START_AT + " AND " + filterNotDeleted();
  }

  public static String filterDeletedAtLte() {
    return NAME_DELETED_AT + " <= " + VALUE_DELETED_AT_THRESHOLD;
  }

  public static String filterHardDeleted() {
    return "(" + NAME_UPDATED_AT + " <= " + VALUE_UPDATED_AT_THRESHOLD + ") OR ("
        + NAME_DELETED_AT + " <= " + VALUE_DELETED_AT_THRESHOLD + ")";
  }

  public static String updateSoftDelete() {
    return "SET " + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + ", "
        + NAME_DELETED_AT + " = " + VALUE_DELETED_AT;
  }

  public static String updateRetentionSoftDelete() {
    return "SET " + NAME_STATUS + " = " + VALUE_STATUS + ", "
        + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + ", "
        + NAME_DELETED_AT + " = " + VALUE_DELETED_AT;
  }

  public static String updateRestore() {
    return "SET " + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + " REMOVE " + NAME_DELETED_AT;
  }

  public static String updateSubmitFinalImage() {
    return UPDATE_SET_PREFIX
        + NAME_IMAGE_REF + UPDATE_ASSIGN + VALUE_IMAGE_REF + ", "
        + NAME_PREVIOUS_STATUS + UPDATE_ASSIGN + NAME_STATUS + ", "
        + NAME_STATUS + UPDATE_ASSIGN + VALUE_FINALS_REQUESTER_PENDING + ", "
        + NAME_UPDATED_AT + UPDATE_ASSIGN + VALUE_UPDATED_AT;
  }

  public static String updateCreatePromotionSummary(boolean hasStatusCount) {
    String expression = "SET "
        + NAME_USER_SUB + " = if_not_exists(" + NAME_USER_SUB + ", " + VALUE_USER_SUB + "), "
        + NAME_CREATED_AT + " = if_not_exists(" + NAME_CREATED_AT + ", " + VALUE_CREATED_AT + "), "
        + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + ", "
        + NAME_VIEW_COUNT + " = if_not_exists(" + NAME_VIEW_COUNT + ", " + VALUE_ZERO + ") "
        + "ADD " + NAME_TOTAL_COUNT + " " + VALUE_ONE;

    if (hasStatusCount) {
      expression += ", " + NAME_STATUS_COUNT + " " + VALUE_ONE;
    }
    return expression;
  }

  public static String updateTouchPromotionSummary() {
    return "SET " + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT;
  }

  public static String updatePromotionSummaryStatusTransition(
      boolean hasFromStatus,
      boolean hasToStatus) {
    String expression = updateTouchPromotionSummary();

    if (hasFromStatus) {
      expression += ", " + NAME_FROM_STATUS_COUNT + " = if_not_exists("
          + NAME_FROM_STATUS_COUNT + ", " + VALUE_ZERO + ") - " + VALUE_ONE;
    }

    if (hasToStatus) {
      expression += ", " + NAME_TO_STATUS_COUNT + " = if_not_exists("
          + NAME_TO_STATUS_COUNT + ", " + VALUE_ZERO + ") + " + VALUE_ONE;
    }

    return expression;
  }

  public static String updateRecordPerformance(boolean start) {
    String base = "SET " + NAME_VIEW_COUNT + " = " + VALUE_VIEW_COUNT + ", "
        + NAME_ORDER_COUNT + " = " + VALUE_ORDER_COUNT + ", "
        + NAME_CAPTURED_AT + " = " + VALUE_CAPTURED_AT + ", "
        + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT;
    return base + ", " + NAME_PREVIOUS_STATUS + " = " + NAME_STATUS
        + ", " + NAME_STATUS + " = " + (start ? VALUE_ACTIVE : VALUE_ENDED);
  }

  public static Map<String, String> namesForFields() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(NAME_ID, PromotionDdbSchema.FIELD_ID);
    names.put(NAME_TARGET_ID, PromotionDdbSchema.FIELD_TARGET_ID);
    names.put(NAME_TARGET_NAME, PromotionDdbSchema.FIELD_TARGET_NAME);
    names.put(NAME_TARGET_STATUS, PromotionDdbSchema.FIELD_TARGET_STATUS);
    names.put(NAME_TARGET_SALE_START_AT, PromotionDdbSchema.FIELD_TARGET_SALE_START_AT);
    names.put(NAME_TARGET_SALE_END_AT, PromotionDdbSchema.FIELD_TARGET_SALE_END_AT);
    names.put(NAME_USER_SUB, PromotionDdbSchema.FIELD_USER_SUB);
    names.put(NAME_TYPE, PromotionDdbSchema.FIELD_TYPE);
    names.put(NAME_STATUS, PromotionDdbSchema.FIELD_STATUS);
    names.put(NAME_PREVIOUS_STATUS, PromotionDdbSchema.FIELD_PREVIOUS_STATUS);
    names.put(NAME_TITLE, PromotionDdbSchema.FIELD_TITLE);
    names.put(NAME_DESCRIPTION, PromotionDdbSchema.FIELD_DESCRIPTION);
    names.put(NAME_PROMOTION_FEE, PromotionDdbSchema.FIELD_PROMOTION_FEE);
    names.put(NAME_START_AT, PromotionDdbSchema.FIELD_START_AT);
    names.put(NAME_END_AT, PromotionDdbSchema.FIELD_END_AT);
    names.put(NAME_CANCEL_REASON, PromotionDdbSchema.FIELD_CANCEL_REASON);
    names.put(NAME_UPDATED_AT, PromotionDdbSchema.FIELD_UPDATED_AT);
    names.put(NAME_DELETED_AT, PromotionDdbSchema.FIELD_DELETED_AT);
    return names;
  }

  public static Map<String, String> namesForSubmitFinalImage() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(NAME_ID, PromotionDdbSchema.FIELD_ID);
    names.put(NAME_IMAGE_REF, PromotionDdbSchema.FIELD_IMAGE_REF);
    names.put(NAME_STATUS, PromotionDdbSchema.FIELD_STATUS);
    names.put(NAME_PREVIOUS_STATUS, PromotionDdbSchema.FIELD_PREVIOUS_STATUS);
    names.put(NAME_UPDATED_AT, PromotionDdbSchema.FIELD_UPDATED_AT);
    return names;
  }

  public static Map<String, String> namesForPromotionSummaryFields(String statusCountName) {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(NAME_USER_SUB, PromotionDdbSchema.FIELD_USER_SUB);
    names.put(NAME_CREATED_AT, PromotionDdbSchema.FIELD_CREATED_AT);
    names.put(NAME_UPDATED_AT, PromotionDdbSchema.FIELD_UPDATED_AT);
    names.put(NAME_VIEW_COUNT, PromotionDdbSchema.FIELD_VIEW_COUNT);
    names.put(NAME_TOTAL_COUNT, PromotionDdbSchema.FIELD_TOTAL_COUNT);
    if (statusCountName != null) {
      names.put(NAME_STATUS_COUNT, statusCountName);
    }
    return names;
  }

  public static Map<String, String> namesForPromotionSummaryTouch() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(NAME_UPDATED_AT, PromotionDdbSchema.FIELD_UPDATED_AT);
    return names;
  }

  public static Map<String, String> namesForPromotionSummaryStatusTransition(
      String fromStatusCountName,
      String toStatusCountName) {
    Map<String, String> names = namesForPromotionSummaryTouch();
    if (fromStatusCountName != null) {
      names.put(NAME_FROM_STATUS_COUNT, fromStatusCountName);
    }
    if (toStatusCountName != null) {
      names.put(NAME_TO_STATUS_COUNT, toStatusCountName);
    }
    return names;
  }
}

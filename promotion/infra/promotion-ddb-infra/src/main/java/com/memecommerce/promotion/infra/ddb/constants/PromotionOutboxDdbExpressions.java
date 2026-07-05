package com.memecommerce.promotion.infra.ddb.constants;

import com.memecommerce.promotion.infra.ddb.schema.PromotionOutboxDdbSchema;
import java.util.LinkedHashMap;
import java.util.Map;

public final class PromotionOutboxDdbExpressions {
  private PromotionOutboxDdbExpressions() {}

  public static final String NAME_ID = PromotionOutboxDdbTokens.NAME_ID;
  public static final String NAME_STATUS = PromotionOutboxDdbTokens.NAME_STATUS;
  public static final String NAME_UPDATED_AT = PromotionOutboxDdbTokens.NAME_UPDATED_AT;
  public static final String NAME_LAST_ERROR = PromotionOutboxDdbTokens.NAME_LAST_ERROR;

  public static final String VALUE_PENDING = PromotionOutboxDdbTokens.VALUE_PENDING;
  public static final String VALUE_PUBLISHED = PromotionOutboxDdbTokens.VALUE_PUBLISHED;
  public static final String VALUE_PROCESSING = PromotionOutboxDdbTokens.VALUE_PROCESSING;
  public static final String VALUE_DONE = PromotionOutboxDdbTokens.VALUE_DONE;
  public static final String VALUE_FAILED = PromotionOutboxDdbTokens.VALUE_FAILED;
  public static final String VALUE_NOW = PromotionOutboxDdbTokens.VALUE_NOW;
  public static final String VALUE_LAST_ERROR = PromotionOutboxDdbTokens.VALUE_LAST_ERROR;

  public static String conditionAttributeNotExistsId() {
    return "attribute_not_exists(" + NAME_ID + ")";
  }

  public static String conditionPending() {
    return NAME_STATUS + " = " + VALUE_PENDING;
  }

  public static String updatePublished() {
    return "SET " + NAME_STATUS + " = " + VALUE_PUBLISHED + ", "
        + NAME_UPDATED_AT + " = " + VALUE_NOW;
  }

  public static String updateProcessing() {
    return "SET " + NAME_STATUS + " = " + VALUE_PROCESSING + ", "
        + NAME_UPDATED_AT + " = " + VALUE_NOW;
  }

  public static String updateDone() {
    return "SET " + NAME_STATUS + " = " + VALUE_DONE + ", "
        + NAME_UPDATED_AT + " = " + VALUE_NOW;
  }

  public static String updateFailed() {
    return "SET " + NAME_STATUS + " = " + VALUE_FAILED + ", "
        + NAME_LAST_ERROR + " = " + VALUE_LAST_ERROR + ", "
        + NAME_UPDATED_AT + " = " + VALUE_NOW;
  }

  public static Map<String, String> namesForId() {
    return Map.of(NAME_ID, PromotionOutboxDdbSchema.FIELD_ID);
  }

  public static Map<String, String> namesForStatusUpdate() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(NAME_STATUS, PromotionOutboxDdbSchema.FIELD_STATUS);
    names.put(NAME_UPDATED_AT, PromotionOutboxDdbSchema.FIELD_UPDATED_AT);
    return names;
  }

  public static Map<String, String> namesForFailedUpdate() {
    Map<String, String> names = namesForStatusUpdate();
    names.put(NAME_LAST_ERROR, PromotionOutboxDdbSchema.FIELD_LAST_ERROR);
    return names;
  }
}

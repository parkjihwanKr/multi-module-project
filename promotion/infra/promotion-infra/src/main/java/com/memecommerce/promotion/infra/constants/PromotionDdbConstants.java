package com.memecommerce.promotion.infra.constants;

public final class PromotionDdbConstants {
  private PromotionDdbConstants() {}

  public static final String FIELD_ID = "id";
  public static final String FIELD_PRODUCT_ID = "productId";
  public static final String FIELD_USER_SUB = "userSub";
  public static final String FIELD_TYPE = "type";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_PREVIOUS_STATUS = "previousStatus";
  public static final String FIELD_CANCEL_REASON = "cancelReason";
  public static final String FIELD_TITLE = "title";
  public static final String FIELD_DESCRIPTION = "description";
  public static final String FIELD_PROMOTION_FEE = "promotionFee";
  public static final String FIELD_START_AT = "startAt";
  public static final String FIELD_END_AT = "endAt";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_DELETED_AT = "deletedAt";

  public static final String INDEX_PRODUCT_ID = "ProductIdIndex";
  public static final String INDEX_USER_SUB_CREATED_AT = "UserSubCreatedAtIndex";
  public static final String INDEX_STATUS_START_AT = "StatusStartAtIndex";
  public static final String INDEX_UPDATED_AT = "UpdatedAtIndex";

  public static final String NAME_ID = "#id";
  public static final String NAME_PRODUCT_ID = "#productId";
  public static final String NAME_USER_SUB = "#userSub";
  public static final String NAME_TYPE = "#type";
  public static final String NAME_STATUS = "#status";
  public static final String NAME_PREVIOUS_STATUS = "#previousStatus";
  public static final String NAME_TITLE = "#title";
  public static final String NAME_DESCRIPTION = "#description";
  public static final String NAME_PROMOTION_FEE = "#promotionFee";
  public static final String NAME_START_AT = "#startAt";
  public static final String NAME_END_AT = "#endAt";
  public static final String NAME_CANCEL_REASON = "#cancelReason";
  public static final String NAME_UPDATED_AT = "#updatedAt";
  public static final String NAME_DELETED_AT = "#deletedAt";

  public static final String VALUE_PRODUCT_ID = ":productId";
  public static final String VALUE_USER_SUB = ":userSub";
  public static final String VALUE_TYPE = ":type";
  public static final String VALUE_STATUS = ":status";
  public static final String VALUE_EXPECTED_STATUS = ":expectedStatus";
  public static final String VALUE_PREVIOUS_STATUS = ":previousStatus";
  public static final String VALUE_TITLE = ":title";
  public static final String VALUE_DESCRIPTION = ":description";
  public static final String VALUE_PROMOTION_FEE = ":promotionFee";
  public static final String VALUE_START_AT = ":startAt";
  public static final String VALUE_END_AT = ":endAt";
  public static final String VALUE_CANCEL_REASON = ":cancelReason";
  public static final String VALUE_UPDATED_AT = ":updatedAt";
  public static final String VALUE_DELETED_AT = ":deletedAt";
  public static final String VALUE_DISPLAY_AT = ":displayAt";
  public static final String VALUE_UPDATED_AT_THRESHOLD = ":updatedAtThreshold";
  public static final String VALUE_DELETED_AT_THRESHOLD = ":deletedAtThreshold";
  public static final String VALUE_UPDATED_AT_CANDIDATE_THRESHOLD = ":updatedAtCandidateThreshold";

  public static final String CONDITION_ATTRIBUTE_NOT_EXISTS_ID = "attribute_not_exists(#id)";

  public static final String CONDITION_EXISTS_ID_AND_MATCH_USER_SUB =
      "attribute_exists(" + NAME_ID + ") AND " + NAME_USER_SUB + " = " + VALUE_USER_SUB;

  public static final String CONDITION_EXISTS_ID_AND_MATCH_USER_SUB_AND_STATUS =
      CONDITION_EXISTS_ID_AND_MATCH_USER_SUB
          + " AND " + NAME_STATUS + " = " + VALUE_EXPECTED_STATUS;

  public static final String CONDITION_EXISTS_ID_AND_MATCH_USER_SUB_AND_NOT_DELETED =
      CONDITION_EXISTS_ID_AND_MATCH_USER_SUB
          + " AND attribute_not_exists(" + NAME_DELETED_AT + ")";

  public static final String CONDITION_EXISTS_ID_AND_MATCH_USER_SUB_AND_DELETED =
      CONDITION_EXISTS_ID_AND_MATCH_USER_SUB
          + " AND attribute_exists(" + NAME_DELETED_AT + ")";

  public static final String KEY_CONDITION_STATUS_AND_START_AT_LTE =
      NAME_STATUS + " = " + VALUE_STATUS
          + " AND " + NAME_START_AT + " <= " + VALUE_DISPLAY_AT;

  public static final String KEY_CONDITION_STATUS_AND_UPDATED_AT_LTE =
      NAME_STATUS + " = " + VALUE_STATUS
          + " AND " + NAME_UPDATED_AT + " <= " + VALUE_UPDATED_AT_CANDIDATE_THRESHOLD;

  public static final String HARD_DELETED_FILTER_EXPRESSION =
      "("
          + PromotionDdbConstants.NAME_UPDATED_AT
          + " <= "
          + PromotionDdbConstants.VALUE_UPDATED_AT_THRESHOLD
          + ") OR ("
          + PromotionDdbConstants.NAME_DELETED_AT
          + " <= "
          + PromotionDdbConstants.VALUE_DELETED_AT_THRESHOLD
          + ")";
  public static final String UPDATE_SET_PREFIX = "SET ";
  public static final String UPDATE_ASSIGN = " = ";
}

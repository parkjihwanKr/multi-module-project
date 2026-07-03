package com.memecommerce.cart.infra.ddb.schema;

public class CartDdbConstants {
  private CartDdbConstants() {}
  public static final String FIELD_ID = "id";
  public static final String FIELD_USER_SUB = "userSub";
  public static final String FIELD_ITEM_TYPE = "itemType";
  public static final String FIELD_ITEM_ID = "itemId";
  public static final String FIELD_TITLE = "title";
  public static final String FIELD_THUMBNAIL_IMAGE_KEY = "thumbnailImageKey";
  public static final String FIELD_QUANTITY = "quantity";
  public static final String FIELD_UNIT_PRICE = "unitPrice";
  public static final String FIELD_TOTAL_PRICE = "totalPrice";
  public static final String FIELD_TOTAL_COUNT = "totalCount";
  public static final String FIELD_SELECTED = "selected";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_VER = "ver";

  public static final String USER_SUB_CREATED_AT_INDEX = "userSub-createdAt-index";

  public static final String NAME_ID = "#id";
  public static final String NAME_USER_SUB = "#userSub";
  public static final String NAME_ITEM_TYPE = "#itemType";
  public static final String NAME_ITEM_ID = "#itemId";
  public static final String NAME_TITLE = "#title";
  public static final String NAME_THUMBNAIL_IMAGE_KEY = "#thumbnailImageKey";
  public static final String NAME_QUANTITY = "#quantity";
  public static final String NAME_UNIT_PRICE = "#unitPrice";
  public static final String NAME_TOTAL_PRICE = "#totalPrice";
  public static final String NAME_TOTAL_COUNT = "#totalCount";
  public static final String NAME_SELECTED = "#selected";
  public static final String NAME_CREATED_AT = "#createdAt";
  public static final String NAME_UPDATED_AT = "#updatedAt";
  public static final String NAME_VER = "#ver";

  public static final String VALUE_USER_SUB = ":userSub";
  public static final String VALUE_QUANTITY = ":quantity";
  public static final String VALUE_TOTAL_PRICE = ":totalPrice";
  public static final String VALUE_TOTAL_COUNT_DELTA = ":totalCountDelta";
  public static final String VALUE_DELETE_COUNT = ":deleteCount";
  public static final String VALUE_UPDATED_AT = ":updatedAt";
  public static final String VALUE_CREATED_AT = ":createdAt";
  public static final String VALUE_VER = ":ver";
  public static final String VALUE_VER_INC = ":verInc";

  public static final String PROJECTION_SUMMARY =
      NAME_ID + ", "
          + NAME_USER_SUB + ", "
          + NAME_ITEM_TYPE + ", "
          + NAME_ITEM_ID + ", "
          + NAME_TITLE + ", "
          + NAME_THUMBNAIL_IMAGE_KEY + ", "
          + NAME_QUANTITY + ", "
          + NAME_UNIT_PRICE + ", "
          + NAME_TOTAL_PRICE + ", "
          + NAME_SELECTED + ", "
          + NAME_CREATED_AT + ", "
          + NAME_UPDATED_AT + ", "
          + NAME_VER;

  @Deprecated
  public static final String FILED_ID = FIELD_ID;

  public static final String CONDITION_ATTRIBUTE_NOT_EXISTS_ID =
      "attribute_not_exists(id)";

  public static final String KEY_CONDITION_USER_SUB =
      NAME_USER_SUB + " = " + VALUE_USER_SUB;

  public static final String UPDATE_PATCH_CART_ITEM_QUANTITY =
      "SET "
          + NAME_QUANTITY + " = " + VALUE_QUANTITY + ", "
          + NAME_TOTAL_PRICE + " = " + VALUE_TOTAL_PRICE + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + " "
          + "ADD " + NAME_VER + " " + VALUE_VER_INC;

  public static final String CONDITION_EXISTS_ID =
      "attribute_exists(" + NAME_ID + ")";

  public static final String CONDITION_SUMMARY_COUNT_CAN_DECREASE =
      "attribute_not_exists(" + NAME_TOTAL_COUNT + ") OR "
          + NAME_TOTAL_COUNT + " >= " + VALUE_DELETE_COUNT;

  public static final String CONDITION_EXISTS_ID_AND_VER =
      CONDITION_EXISTS_ID + " "
          + "AND " + NAME_VER + " = " + VALUE_VER;
}

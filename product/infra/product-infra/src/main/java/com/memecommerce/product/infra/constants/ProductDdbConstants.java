package com.memecommerce.product.infra.constants;

public final class ProductDdbConstants {
  private ProductDdbConstants() {}

  public static final String FIELD_ID = "id";
  public static final String FIELD_PRODUCT_ID = "productId";
  public static final String FIELD_USER_SUB = "userSub";
  public static final String FIELD_NAME = "name";
  public static final String FIELD_DESCRIPTION = "description";
  public static final String FIELD_PRICE = "price";
  public static final String FIELD_CATEGORIES = "categories";
  public static final String FIELD_TAGS = "tags";
  public static final String FIELD_SEARCHABLE = "searchable";
  public static final String FIELD_SEARCH_BOOST_SCORE = "searchBoostScore";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_SALE_START_AT = "saleStartAt";
  public static final String FIELD_SALE_END_AT = "saleEndAt";
  public static final String FIELD_CERT_VISIBILITY = "certVisibility";
  public static final String FIELD_COVER_IMAGE_KEY = "coverImageKey";
  public static final String FIELD_IMAGE_KEY_LIST = "imageKeyList";
  public static final String FIELD_CERTIFICATE_KEY_LIST = "certificateKeyList";
  public static final String FIELD_STATUS_CREATED_AT = "statusCreatedAt";
  public static final String FIELD_PREVIOUS_STATUS = "previousStatus";
  public static final String FIELD_VER = "ver";
  public static final String FIELD_OWNER_NICKNAME = "ownerNickname";
  public static final String FIELD_AVAILABLE_QTY = "availableQty";
  public static final String FIELD_RESERVED_QTY = "reservedQty";
  public static final String FIELD_TOTAL_QTY = "totalQty";

  public static final String INDEX_NAME = "NameIndex";
  public static final String INDEX_USER_SUB = "UserSubIndex";
  public static final String INDEX_USER_SUB_CREATED_AT = "UserSubCreatedAtIndex";
  public static final String INDEX_STATUS_CREATED_AT = "StatusCreatedAtIndex";
  public static final String INDEX_STATUS_PRICE = "StatusPriceIndex";
  public static final String INDEX_UPDATED_AT = "UpdatedAtIndex";

  public static final String UNIQUE_PRODUCT_NAME_PREFIX = "UNIQUE#PRODUCT_NAME#";

  public static final String NAME_ID = "#id";
  public static final String NAME_PK = "#pk";
  public static final String NAME_USER_SUB = "#userSub";
  public static final String NAME_NAME = "#name";
  public static final String NAME_DESCRIPTION = "#description";
  public static final String NAME_PRICE = "#price";
  public static final String NAME_CATEGORIES = "#categories";
  public static final String NAME_TAGS = "#tags";
  public static final String NAME_SEARCHABLE = "#searchable";
  public static final String NAME_SEARCH_BOOST_SCORE = "#searchBoostScore";
  public static final String NAME_STATUS = "#status";
  public static final String NAME_CREATED_AT = "#createdAt";
  public static final String NAME_UPDATED_AT = "#updatedAt";
  public static final String NAME_CERT_VISIBILITY = "#certVisibility";
  public static final String NAME_COVER_IMAGE_KEY = "#coverImageKey";
  public static final String NAME_IMAGE_KEY_LIST = "#imageKeyList";
  public static final String NAME_CERTIFICATE_KEY_LIST = "#certificateKeyList";
  public static final String NAME_STATUS_CREATED_AT = "#statusCreatedAt";
  public static final String NAME_PREVIOUS_STATUS = "#previousStatus";
  public static final String NAME_VER = "#ver";
  public static final String NAME_PRODUCT_ID = "#productId";
  public static final String NAME_AVAILABLE_QTY = "#availableQty";
  public static final String NAME_RESERVED_QTY = "#reservedQty";
  public static final String NAME_TOTAL_QTY = "#totalQty";

  public static final String VALUE_NAME = ":name";
  public static final String VALUE_USER_SUB = ":userSub";
  public static final String VALUE_DESCRIPTION = ":description";
  public static final String VALUE_PRICE = ":price";
  public static final String VALUE_CATEGORIES = ":categories";
  public static final String VALUE_TAGS = ":tags";
  public static final String VALUE_SEARCHABLE = ":searchable";
  public static final String VALUE_SEARCH_BOOST_SCORE = ":searchBoostScore";
  public static final String VALUE_STATUS = ":status";
  public static final String VALUE_CREATED_AT = ":createdAt";
  public static final String VALUE_UPDATED_AT = ":updatedAt";
  public static final String VALUE_CERT_VISIBILITY = ":certVisibility";
  public static final String VALUE_COVER_IMAGE_KEY = ":coverImageKey";
  public static final String VALUE_IMAGE_KEY_LIST = ":imageKeyList";
  public static final String VALUE_CERTIFICATE_KEY_LIST = ":certificateKeyList";
  public static final String VALUE_STATUS_CREATED_AT = ":statusCreatedAt";
  public static final String VALUE_PREVIOUS_STATUS = ":previousStatus";
  public static final String VALUE_EXPECTED_STATUS = ":expectedStatus";
  public static final String VALUE_EXPECTED_VER = ":expectedVer";
  public static final String VALUE_PRODUCT_ID = ":pid";
  public static final String VALUE_QUANTITY = ":quantity";
  public static final String VALUE_ZERO = ":zero";
  public static final String VALUE_ONE = ":one";
  public static final String VALUE_NULL = ":null";

  public static final String CONDITION_ATTRIBUTE_NOT_EXISTS_ID =
      "attribute_not_exists(" + NAME_PK + ")";

  public static final String CONDITION_ATTRIBUTE_NOT_EXISTS_ID_NAME =
      "attribute_not_exists(" + NAME_ID + ")";

  public static final String CONDITION_ATTRIBUTE_NOT_EXISTS_PRODUCT_ID =
      "attribute_not_exists(" + NAME_PRODUCT_ID + ")";

  public static final String CONDITION_ATTRIBUTE_EXISTS_ID =
      "attribute_exists(" + NAME_ID + ")";

  public static final String CONDITION_EXISTS_ID_AND_MATCH_USER_SUB =
      "attribute_exists(" + NAME_ID + ") AND " + NAME_USER_SUB + " = " + VALUE_USER_SUB;

  public static final String CONDITION_EXISTS_OWNER_STATUS_AND_VER =
      "attribute_exists(" + NAME_ID + ")"
          + " AND " + NAME_USER_SUB + " = " + VALUE_USER_SUB
          + " AND " + NAME_STATUS + " = " + VALUE_EXPECTED_STATUS
          + " AND " + NAME_VER + " = " + VALUE_EXPECTED_VER;

  public static final String CONDITION_EXISTS_ID_AND_MATCH_PRODUCT_ID =
      "attribute_exists(" + NAME_ID + ") AND " + NAME_PRODUCT_ID + " = " + VALUE_PRODUCT_ID;

  public static final String CONDITION_NAME_EQUALS =
      NAME_NAME + " = " + VALUE_NAME;

  public static final String CONDITION_TXN_ATTRIBUTE_NOT_EXISTS_ID =
      "attribute_not_exists(" + NAME_ID + ")";

  public static final String CONDITION_TXN_ATTRIBUTE_NOT_EXISTS_PRODUCT_ID =
      "attribute_not_exists(" + NAME_PRODUCT_ID + ")";

  public static final String CONDITION_TXN_EXISTS_ID_AND_MATCH_USER_SUB =
      "attribute_exists(" + NAME_ID + ") AND " + NAME_USER_SUB + " = " + VALUE_USER_SUB;

  public static final String CONDITION_TXN_DELETE_UNIQUE_NAME =
      "attribute_exists(" + NAME_ID + ") AND " + NAME_PRODUCT_ID + " = " + VALUE_PRODUCT_ID;

  public static final String CONDITION_TXN_UPDATE_INVENTORY =
      "attribute_exists(" + NAME_PRODUCT_ID + ") AND if_not_exists("
          + NAME_RESERVED_QTY + ", " + VALUE_ZERO + ") <= " + VALUE_QUANTITY;

  public static final String UPDATE_SET_STATUS =
      "SET " + NAME_STATUS + " = " + VALUE_STATUS;

  public static final String UPDATE_SET_UPDATE_FIELDS =
      "SET "
          + NAME_NAME + " = " + VALUE_NAME
          + ", " + NAME_DESCRIPTION + " = " + VALUE_DESCRIPTION
          + ", " + NAME_PRICE + " = " + VALUE_PRICE
          + ", " + NAME_CATEGORIES + " = " + VALUE_CATEGORIES
          + ", " + NAME_STATUS + " = " + VALUE_STATUS
          + ", " + NAME_COVER_IMAGE_KEY + " = " + VALUE_COVER_IMAGE_KEY
          + ", " + NAME_IMAGE_KEY_LIST + " = " + VALUE_IMAGE_KEY_LIST
          + ", " + NAME_CERTIFICATE_KEY_LIST + " = " + VALUE_CERTIFICATE_KEY_LIST
          + ", " + NAME_CERT_VISIBILITY + " = " + VALUE_CERT_VISIBILITY
          + ", " + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT
          + ", " + NAME_STATUS_CREATED_AT + " = " + VALUE_STATUS_CREATED_AT;

  public static final String UPDATE_SET_STATUS_WITH_TIMESTAMPS =
      "SET "
          + NAME_STATUS + " = " + VALUE_STATUS
          + ", " + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT
          + ", " + NAME_STATUS_CREATED_AT + " = " + VALUE_STATUS_CREATED_AT;

  public static final String UPDATE_SOFT_DELETE =
      "SET "
          + NAME_PREVIOUS_STATUS + " = " + VALUE_PREVIOUS_STATUS
          + ", " + NAME_STATUS + " = " + VALUE_STATUS
          + ", " + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT
          + ", " + NAME_STATUS_CREATED_AT + " = " + VALUE_STATUS_CREATED_AT
          + ", " + NAME_SEARCHABLE + " = " + VALUE_SEARCHABLE
          + ", " + NAME_VER + " = " + NAME_VER + " + " + VALUE_ONE;

  public static final String UPDATE_RESTORE =
      "SET "
          + NAME_STATUS + " = " + VALUE_STATUS
          + ", " + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT
          + ", " + NAME_STATUS_CREATED_AT + " = " + VALUE_STATUS_CREATED_AT
          + ", " + NAME_SEARCHABLE + " = " + VALUE_SEARCHABLE
          + ", " + NAME_VER + " = " + NAME_VER + " + " + VALUE_ONE
          + " REMOVE " + NAME_PREVIOUS_STATUS;

  public static final String UPDATE_SET_TXN_PRODUCT_FIELDS =
      "SET "
          + NAME_NAME + " = " + VALUE_NAME
          + ", " + NAME_DESCRIPTION + " = " + VALUE_DESCRIPTION
          + ", " + NAME_PRICE + " = " + VALUE_PRICE
          + ", " + NAME_CATEGORIES + " = " + VALUE_CATEGORIES
          + ", " + NAME_STATUS + " = " + VALUE_STATUS
          + ", " + NAME_COVER_IMAGE_KEY + " = " + VALUE_COVER_IMAGE_KEY
          + ", " + NAME_IMAGE_KEY_LIST + " = " + VALUE_IMAGE_KEY_LIST
          + ", " + NAME_CERTIFICATE_KEY_LIST + " = " + VALUE_CERTIFICATE_KEY_LIST
          + ", " + NAME_CERT_VISIBILITY + " = " + VALUE_CERT_VISIBILITY
          + ", " + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT
          + ", " + NAME_STATUS_CREATED_AT + " = " + VALUE_STATUS_CREATED_AT
          + ", " + NAME_PREVIOUS_STATUS + " = " + VALUE_NULL;

  public static final String UPDATE_SET_TXN_INVENTORY_FIELDS =
      "SET "
          + NAME_AVAILABLE_QTY
          + " = "
          + VALUE_QUANTITY
          + " - if_not_exists("
          + NAME_RESERVED_QTY
          + ", "
          + VALUE_ZERO
          + ")"
          + ", "
          + NAME_TOTAL_QTY
          + " = "
          + VALUE_QUANTITY
          + ", "
          + NAME_UPDATED_AT
          + " = "
          + VALUE_UPDATED_AT;
}
package com.memecommerce.product.infra.constants;

/**
 * @deprecated DDB 물리 스키마는 {@link ProductDdbSchema}를 직접 사용한다.
 *     Expression token / condition / update expression은 {@link ProductDdbExpressions}를 사용한다.
 */
@Deprecated
public final class ProductDdbConstants {

  private ProductDdbConstants() {
  }

  public static final String FIELD_ID = ProductDdbSchema.FIELD_ID;
  public static final String FIELD_PRODUCT_ID = ProductDdbSchema.FIELD_PRODUCT_ID;
  public static final String FIELD_USER_SUB = ProductDdbSchema.FIELD_USER_SUB;
  public static final String FIELD_NAME = ProductDdbSchema.FIELD_NAME;
  public static final String FIELD_DESCRIPTION = ProductDdbSchema.FIELD_DESCRIPTION;
  public static final String FIELD_PRICE = ProductDdbSchema.FIELD_PRICE;
  public static final String FIELD_CATEGORIES = ProductDdbSchema.FIELD_CATEGORIES;
  public static final String FIELD_TAGS = ProductDdbSchema.FIELD_TAGS;
  public static final String FIELD_SEARCHABLE = ProductDdbSchema.FIELD_SEARCHABLE;
  public static final String FIELD_SEARCH_BOOST_SCORE = ProductDdbSchema.FIELD_SEARCH_BOOST_SCORE;
  public static final String FIELD_STATUS = ProductDdbSchema.FIELD_STATUS;
  public static final String FIELD_CREATED_AT = ProductDdbSchema.FIELD_CREATED_AT;
  public static final String FIELD_UPDATED_AT = ProductDdbSchema.FIELD_UPDATED_AT;
  public static final String FIELD_SALE_START_AT = ProductDdbSchema.FIELD_SALE_START_AT;
  public static final String FIELD_SALE_END_AT = ProductDdbSchema.FIELD_SALE_END_AT;
  public static final String FIELD_CERT_VISIBILITY = ProductDdbSchema.FIELD_CERT_VISIBILITY;
  public static final String FIELD_COVER_IMAGE_KEY = ProductDdbSchema.FIELD_COVER_IMAGE_KEY;
  public static final String FIELD_IMAGE_KEY_LIST = ProductDdbSchema.FIELD_IMAGE_KEY_LIST;
  public static final String FIELD_CERTIFICATE_KEY_LIST = ProductDdbSchema.FIELD_CERTIFICATE_KEY_LIST;
  public static final String FIELD_STATUS_CREATED_AT = ProductDdbSchema.FIELD_STATUS_CREATED_AT;
  public static final String FIELD_PREVIOUS_STATUS = ProductDdbSchema.FIELD_PREVIOUS_STATUS;
  public static final String FIELD_VER = ProductDdbSchema.FIELD_VER;
  public static final String FIELD_OWNER_NICKNAME = ProductDdbSchema.FIELD_OWNER_NICKNAME;
  public static final String FIELD_AVAILABLE_QTY = ProductDdbSchema.FIELD_AVAILABLE_QTY;
  public static final String FIELD_RESERVED_QTY = ProductDdbSchema.FIELD_RESERVED_QTY;
  public static final String FIELD_TOTAL_QTY = ProductDdbSchema.FIELD_TOTAL_QTY;

  public static final String INDEX_NAME = ProductDdbSchema.INDEX_NAME;
  public static final String INDEX_USER_SUB = ProductDdbSchema.INDEX_USER_SUB;
  public static final String INDEX_USER_SUB_CREATED_AT = ProductDdbSchema.INDEX_USER_SUB_CREATED_AT;
  public static final String INDEX_STATUS_CREATED_AT = ProductDdbSchema.INDEX_STATUS_CREATED_AT;
  public static final String INDEX_STATUS_PRICE = ProductDdbSchema.INDEX_STATUS_PRICE;
  public static final String INDEX_UPDATED_AT = ProductDdbSchema.INDEX_UPDATED_AT;

  public static final String UNIQUE_PRODUCT_NAME_PREFIX = ProductDdbSchema.UNIQUE_PRODUCT_NAME_PREFIX;
}
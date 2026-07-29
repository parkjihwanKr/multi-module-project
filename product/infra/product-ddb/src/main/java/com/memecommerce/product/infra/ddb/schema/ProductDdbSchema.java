package com.memecommerce.product.infra.ddb.schema;

public final class ProductDdbSchema {

  private ProductDdbSchema() {}

  public static final String FIELD_ID = "id";
  public static final String FIELD_PRODUCT_ID = "productId";
  public static final String FIELD_USER_SUB = "userSub";
  public static final String FIELD_NAME = "name";
  public static final String FIELD_DESCRIPTION = "description";
  public static final String FIELD_PRICE = "price";
  public static final String FIELD_CATEGORIES = "categories";
  public static final String FIELD_COLOR = "color";
  public static final String FIELD_SIZE = "size";
  public static final String FIELD_TAGS = "tags";
  public static final String FIELD_SEARCHABLE = "searchable";
  public static final String FIELD_SEARCH_BOOST_SCORE = "searchBoostScore";
  public static final String FIELD_TOTAL_COUNT = "totalCount";
  public static final String FIELD_ACTIVE_COUNT = "activeCount";
  public static final String FIELD_ON_SALE_COUNT = "onSaleCount";
  public static final String FIELD_COMING_SOON_COUNT = "comingSoonCount";
  public static final String FIELD_SOLD_OUT_COUNT = "soldOutCount";
  public static final String FIELD_REVIEW_PENDING_COUNT = "reviewPendingCount";
  public static final String FIELD_REJECTED_COUNT = "rejectedCount";
  public static final String FIELD_DELETED_COUNT = "deletedCount";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_SALE_START_AT = "saleStartAt";
  public static final String FIELD_SALE_END_AT = "saleEndAt";
  public static final String FIELD_CERT_VISIBILITY = "certVisibility";
  public static final String FIELD_COVER_IMAGE_KEY = "coverImageKey";
  public static final String FIELD_THUMBNAIL_PRODUCT_IMAGE_KEY = "thumbnailProductImageKey";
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

}

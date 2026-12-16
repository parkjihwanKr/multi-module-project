package com.memecommerce.commerce.catalog.infra.ddb.schema;

public final class CommerceCatalogDdbSchema {

  private CommerceCatalogDdbSchema() {
  }

  public static final String FIELD_ID = "id";
  public static final String FIELD_SOURCE_ID = "sourceId";
  public static final String FIELD_SOURCE_TYPE = "sourceType";
  public static final String FIELD_CATALOG_TYPE = "catalogType";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_CATALOG_STATUS = "catalogStatus";
  public static final String FIELD_SOURCE_STATUS = "sourceStatus";
  public static final String FIELD_OWNER_SUB = "ownerSub";
  public static final String FIELD_OWNER_NICKNAME = "ownerNickname";
  public static final String FIELD_OWNER_EMOJI_ITEM_KEY = "ownerEmojiItemKey";
  public static final String FIELD_NAME = "name";
  public static final String FIELD_SEARCH_NAME_KEY = "searchNameKey";
  public static final String FIELD_DESCRIPTION = "description";
  public static final String FIELD_CATEGORY = "category";
  public static final String FIELD_COLOR = "color";
  public static final String FIELD_SIZE = "size";
  public static final String FIELD_CERTIFICATES_TO_STRING = "certificatesToString";
  public static final String FIELD_CERT_VISIBILITY = "certVisibility";
  public static final String FIELD_THUMBNAIL_IMAGE_KEY = "thumbnailImageKey";
  public static final String FIELD_IMAGE_KEY_LIST = "imageKeyList";
  public static final String FIELD_PRICE = "price";
  public static final String FIELD_TAGS = "tags";
  public static final String FIELD_VIEW_COUNT = "viewCount";
  public static final String FIELD_SEARCH_BOOST_SCORE = "searchBoostScore";
  public static final String FIELD_SEARCHABLE = "searchable";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_SALE_START_AT = "saleStartAt";
  public static final String FIELD_SALE_END_AT = "saleEndAt";
  public static final String FIELD_VER = "ver";

  public static final String INDEX_CATALOG_TYPE_UPDATED_AT = "CatalogTypeUpdatedAtIndex";
  public static final String INDEX_SOURCE_TYPE_UPDATED_AT = "SourceTypeUpdatedAtIndex";
  public static final String INDEX_CATALOG_STATUS_UPDATED_AT = "CatalogStatusUpdatedAtIndex";
  public static final String INDEX_SOURCE_STATUS_UPDATED_AT = "SourceStatusUpdatedAtIndex";
  public static final String INDEX_CATEGORY_UPDATED_AT = "CategoryUpdatedAtIndex";
  public static final String INDEX_OWNER_EMOJI_ITEM_UPDATED_AT = "OwnerEmojiItemUpdatedAtIndex";
  public static final String INDEX_NAME_CREATED_AT = "NameCreatedAtIndex";
}

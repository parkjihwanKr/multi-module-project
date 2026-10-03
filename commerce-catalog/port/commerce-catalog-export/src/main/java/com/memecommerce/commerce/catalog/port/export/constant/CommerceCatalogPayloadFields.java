package com.memecommerce.commerce.catalog.port.export.constant;

/** 파일 Workflow에서 사용하는 commerce-catalog payload 필드명 계약. */
public final class CommerceCatalogPayloadFields {
  private CommerceCatalogPayloadFields() {}

  public static final String ID = "id";
  public static final String NAME = "name";
  public static final String DESCRIPTION = "description";
  public static final String PRICE = "price";
  public static final String CATEGORY = "category";
  public static final String COLOR = "color";
  public static final String SIZE = "size";
  public static final String CERTIFICATES_TO_STRING = "certificatesToString";
  public static final String CERT_VISIBILITY = "certVisibility";
  public static final String OWNER_SUB = "ownerSub";
  public static final String OWNER_NICKNAME = "ownerNickname";
  public static final String THUMBNAIL_IMAGE_KEY = "thumbnailImageKey";
  public static final String IMAGE_KEY_LIST = "imageKeyList";
  public static final String TAGS = "tags";
  public static final String SEARCHABLE = "searchable";
  public static final String SEARCH_BOOST_SCORE = "searchBoostScore";
  public static final String STATUS = "status";
  public static final String CREATED_AT = "createdAt";
  public static final String SALE_START_AT = "saleStartAt";
  public static final String SALE_END_AT = "saleEndAt";
}

package com.memecommerce.product.port.export.constant;

/** 파일 Workflow에서 사용하는 product payload 필드명 계약. */
public final class ProductDraftPayloadFields {
  private ProductDraftPayloadFields() {}

  public static final String PRODUCT_ID = "productId";
  public static final String ID = "id";
  public static final String NAME = "name";
  public static final String DESCRIPTION = "description";
  public static final String VARIANTS = "variants";
  public static final String QUANTITY = "quantity";
  public static final String PRICE = "price";
  public static final String CATEGORY = "category";
  public static final String COLOR = "color";
  public static final String SIZE = "size";
  public static final String TAGS = "tags";
  public static final String COVER_IMAGE_KEY = "coverImageKey";
  public static final String THUMBNAIL_PRODUCT_IMAGE_KEY = "thumbnailProductImageKey";
  public static final String IMAGE_KEY_LIST = "imageKeyList";
  public static final String CERTIFICATE_KEY_LIST = "certificateKeyList";
  public static final String CERTIFICATE_VISIBLE = "certificateVisible";
  public static final String IS_CERTIFICATE_VISIBLE = "isCertificateVisible";
  public static final String SEARCHABLE = "searchable";
  public static final String SEARCH_BOOST_SCORE = "searchBoostScore";
  public static final String SALE_START_AT = "saleStartAt";
  public static final String SALE_END_AT = "saleEndAt";
}

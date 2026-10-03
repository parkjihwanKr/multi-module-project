package com.memecommerce.emoji.port.export.constant;

/** 파일 Workflow에서 사용하는 emoji payload 필드명 계약. */
public final class EmojiDraftPayloadFields {
  private EmojiDraftPayloadFields() {}

  public static final String NAME = "name";
  public static final String DESCRIPTION = "description";
  public static final String IS_DERIVATIVE = "isDerivative";
  public static final String IMAGES = "images";
  public static final String COVER_IMAGE = "coverImage";
  public static final String TAGS = "tags";
  public static final String SALE_START_AT = "saleStartAt";
  public static final String SALE_END_AT = "saleEndAt";
  public static final String SEARCHABLE = "searchable";
  public static final String PRICE = "price";
  public static final String SIZE = "size";
  public static final String MIME_TYPE = "mimeType";
  public static final String FILE_KEY = "fileKey";
  public static final String ORIGINAL_FILENAME = "originalFilename";
  public static final String IS_PRIMARY = "isPrimary";
}

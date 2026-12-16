package com.memecommerce.emoji.infra.ddb.schema;

public final class EmojiDdbSchema {

  private EmojiDdbSchema() {}

  // 1) EmojiPack root fields
  public static final String FIELD_ID = "id";
  public static final String FIELD_OWNER_SUB = "ownerSub";
  public static final String FIELD_OWNER_NICKNAME = "ownerNickname";
  public static final String FIELD_NAME = "name";
  public static final String FIELD_DESCRIPTION = "description";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_PREVIOUS_STATUS = "previousStatus";
  public static final String FIELD_TAGS = "tags";
  public static final String FIELD_PRICE = "price";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_SALE_START_AT = "saleStartAt";
  public static final String FIELD_SALE_END_AT = "saleEndAt";
  public static final String FIELD_IS_DELETED = "isDeleted";
  public static final String FIELD_DELETED_AT = "deletedAt";
  public static final String FIELD_VER = "ver";
  public static final String FIELD_PRIMARY_IMAGE_KEY = "primaryImageKey";
  public static final String FIELD_EMOJI_IMAGE_REFS = "emojiImageRefs";
  public static final String FIELD_IS_DERIVATIVE = "isDerivative";
  public static final String FIELD_SEARCHABLE = "searchable";
  public static final String FIELD_SEARCH_BOOST_SCORE = "searchBoostScore";
  public static final String FIELD_REJECT_REASON = "rejectReason";
  public static final String FIELD_COMMISSION_REJECT_REASON = "commissionRejectReason";
  public static final String FIELD_REFUND_REASON = "refundReason";

  // 2) EmojiImageRef fields
  public static final String FIELD_FILE_ID = "fileId";
  public static final String FIELD_FILE_KEY = "fileKey";
  public static final String FIELD_ORIGINAL_FILENAME = "originalFilename";
  public static final String FIELD_MIME_TYPE = "mimeType";
  public static final String FIELD_SIZE = "size";
  public static final String FIELD_PRIMARY = "primary";

  // 3) Common key fields
  public static final String FIELD_PK = "pk";
  public static final String FIELD_SK = "sk";

  // 4) Index names
  public static final String INDEX_ALL_BY_CREATED_AT = "StatusCreatedAtIndex";
  public static final String INDEX_OWNER_BY_CREATED_AT = "OwnerSubCreatedAtIndex";
}

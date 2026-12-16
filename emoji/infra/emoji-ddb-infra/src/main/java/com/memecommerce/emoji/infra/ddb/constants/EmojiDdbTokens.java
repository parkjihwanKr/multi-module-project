package com.memecommerce.emoji.infra.ddb.constants;

public final class EmojiDdbTokens {

  private EmojiDdbTokens() {}

  // 1) Expression name aliases
  public static final String NAME_ID = "#id";
  public static final String NAME_OWNER_SUB = "#ownerSub";
  public static final String NAME_NAME = "#name";
  public static final String NAME_DESCRIPTION = "#description";
  public static final String NAME_STATUS = "#status";
  public static final String NAME_PREVIOUS_STATUS = "#previousStatus";
  public static final String NAME_TAGS = "#tags";
  public static final String NAME_PRICE = "#price";
  public static final String NAME_CREATED_AT = "#createdAt";
  public static final String NAME_UPDATED_AT = "#updatedAt";
  public static final String NAME_SALE_START_AT = "#saleStartAt";
  public static final String NAME_SALE_END_AT = "#saleEndAt";
  public static final String NAME_IS_DELETED = "#isDeleted";
  public static final String NAME_DELETED_AT = "#deletedAt";
  public static final String NAME_VER = "#ver";
  public static final String NAME_PRIMARY_IMAGE_KEY = "#primaryImageKey";
  public static final String NAME_EMOJI_IMAGE_REFS = "#emojiImageRefs";
  public static final String NAME_IS_DERIVATIVE = "#isDerivative";
  public static final String NAME_SEARCHABLE = "#searchable";
  public static final String NAME_SEARCH_BOOST_SCORE = "#searchBoostScore";
  public static final String NAME_REJECT_REASON = "#rejectReason";
  public static final String NAME_COMMISSION_REJECT_REASON = "#commissionRejectReason";
  public static final String VALUE_COMMISSION_REJECT_REASON = ":commissionRejectReason";
  public static final String NAME_REFUND_REASON = "#refundReason";

  // 2) Expression value aliases
  public static final String VALUE_OWNER_SUB = ":ownerSub";
  public static final String VALUE_NAME = ":name";
  public static final String VALUE_DESCRIPTION = ":description";
  public static final String VALUE_STATUS = ":status";
  public static final String VALUE_IS_DELETED = ":isDeleted";
  public static final String VALUE_PREVIOUS_STATUS = ":previousStatus";
  public static final String VALUE_TAGS = ":tags";
  public static final String VALUE_PRICE = ":price";
  public static final String VALUE_SALE_START_AT = ":saleStartAt";
  public static final String VALUE_SALE_END_AT = ":saleEndAt";
  public static final String VALUE_IS_DERIVATIVE = ":isDerivative";
  public static final String VALUE_SEARCHABLE = ":searchable";
  public static final String VALUE_SEARCH_BOOST_SCORE = ":searchBoostScore";
  public static final String VALUE_PRIMARY_IMAGE_KEY = ":primaryImageKey";
  public static final String VALUE_EMOJI_IMAGE_REFS = ":emojiImageRefs";
  public static final String VALUE_UPDATED_AT = ":updatedAt";
  public static final String VALUE_EXPECTED_VER = ":expectedVer";
  public static final String VALUE_NEXT_VER = ":nextVer";
  public static final String VALUE_VER = ":ver";
  public static final String VALUE_ONE = ":one";
  public static final String VALUE_ZERO = ":zero";
  public static final String VALUE_TRUE = ":true";
  public static final String VALUE_FALSE = ":false";
  public static final String VALUE_DELETE_AT = ":deleteAt";
  public static final String VALUE_PENDING = ":pending";
  public static final String VALUE_REJECTED = ":rejected";
  public static final String VALUE_REFUND_REASON = ":refundReason";
}

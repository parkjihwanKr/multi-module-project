package com.memecommerce.memeemoji.infra.ddb.schema;

public final class MemeEmojiDdbSchema {

  private MemeEmojiDdbSchema() {
  }

  public static final String FIELD_ID = "id";
  public static final String FIELD_MEME_ID = "memeId";
  public static final String FIELD_EMOJI_ID = "emojiId";
  public static final String FIELD_OWNER_SUB = "ownerSub";
  public static final String FIELD_OWNER_NICKNAME = "ownerNickname";
  public static final String FIELD_EMOJI_ILLUSTRATOR = "emojiIllustrator";
  public static final String FIELD_NAME = "name";
  public static final String FIELD_DESCRIPTION = "description";
  public static final String FIELD_DETAILS = "details";
  public static final String FIELD_MEME_EMOJI_IMAGE_REFS = "memeEmojiImageRefs";
  public static final String FIELD_PRICE = "price";
  public static final String FIELD_FEE = "fee";
  public static final String FIELD_PREVIOUS_STATUS = "previousStatus";
  public static final String FIELD_COMMISSION_REJECT_REASON = "commissionRejectReason";
  public static final String LEGACY_FIELD_CANCEL_REASON = "cancelReason";
  public static final String FIELD_REFUND_REASON = "refundReason";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_REVIEW_STAGE = "reviewStage";
  public static final String FIELD_FINAL_STAGE = "finalStage";
  public static final String FIELD_TAGS = "tags";
  public static final String FIELD_SEARCHABLE = "searchable";
  public static final String FIELD_SEARCH_BOOST_SCORE = "searchBoostScore";
  public static final String FIELD_SALE_START_AT = "saleStartAt";
  public static final String FIELD_SALE_END_AT = "saleEndAt";
  public static final String FIELD_REQUEST_LIMIT = "requestLimit";
  public static final String FIELD_IS_DELETED = "isDeleted";
  public static final String FIELD_DELETED_AT = "deletedAt";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_VER = "ver";
  public static final String FIELD_DRAFT_APPROVED_BY_ADMIN = "draftApprovedByAdmin";
  public static final String FIELD_DRAFT_APPROVED_BY_ILLUSTRATOR = "draftApprovedByIllustrator";
  public static final String FIELD_DRAFT_REJECTED = "draftRejected";
  public static final String FIELD_FINAL_APPROVED_BY_ADMIN = "finalApprovedByAdmin";
  public static final String FIELD_FINAL_APPROVED_BY_OWNER = "finalApprovedByOwner";
  public static final String FIELD_FINAL_REJECTED = "finalRejected";

  public static final String STATUS_CREATED_AT_INDEX = "StatusCreatedAtIndex";
  public static final String REVIEW_STAGE_CREATED_AT_INDEX = "ReviewStageCreatedAtIndex";
  public static final String FINAL_STAGE_CREATED_AT_INDEX = "FinalStageCreatedAtIndex";
  public static final String OWNER_SUB_CREATED_AT_INDEX = "OwnerSubCreatedAtIndex";

  public static final String STATUS_DRAFT_REJECTED = "DRAFT_REJECTED";
  public static final String STATUS_FINAL_REJECTED = "FINAL_REJECTED";
  public static final String STATUS_FINAL_PENDING = "FINAL_PENDING";
}

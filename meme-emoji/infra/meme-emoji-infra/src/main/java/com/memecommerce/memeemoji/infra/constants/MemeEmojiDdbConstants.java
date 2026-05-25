package com.memecommerce.memeemoji.infra.constants;

import java.util.Map;

public final class MemeEmojiDdbConstants {
  private MemeEmojiDdbConstants() {}

  public static final String FIELD_ID = "id";
  public static final String FIELD_MEME_ID = "memeId";
  public static final String FIELD_EMOJI_ID = "emojiId";
  public static final String FIELD_OWNER_SUB = "ownerSub";
  public static final String FIELD_EMOJI_ILLUSTRATOR = "emojiIllustrator";
  public static final String FIELD_NAME = "name";
  public static final String FIELD_DESCRIPTION = "description";
  public static final String FIELD_DETAILS = "details";
  public static final String FIELD_MEME_EMOJI_IMAGE_REFS = "memeEmojiImageRefs";
  public static final String FIELD_AMOUNT = "amount";
  public static final String FIELD_PRICE = "price";
  public static final String FIELD_FEE = "fee";
  public static final String FIELD_REASON = "reason";
  public static final String FIELD_STATUS = "status";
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

  public static final String NAME_ID = "#id";
  public static final String NAME_MEME_ID = "#memeId";
  public static final String NAME_EMOJI_ID = "#emojiId";
  public static final String NAME_OWNER_SUB = "#ownerSub";
  public static final String NAME_EMOJI_ILLUSTRATOR = "#emojiIllustrator";
  public static final String NAME_NAME = "#name";
  public static final String NAME_DESCRIPTION = "#description";
  public static final String NAME_DETAILS = "#details";
  public static final String NAME_MEME_EMOJI_IMAGE_REFS = "#memeEmojiImageRefs";
  public static final String NAME_FEE = "#fee";
  public static final String NAME_REASON = "#reason";
  public static final String NAME_STATUS = "#status";
  public static final String NAME_IS_DELETED = "#isDeleted";
  public static final String NAME_DELETED_AT = "#deletedAt";
  public static final String NAME_CREATED_AT = "#createdAt";
  public static final String NAME_UPDATED_AT = "#updatedAt";
  public static final String NAME_VER = "#ver";
  public static final String NAME_DRAFT_APPROVED_BY_ADMIN = "#draftApprovedByAdmin";
  public static final String NAME_DRAFT_APPROVED_BY_ILLUSTRATOR = "#draftApprovedByIllustrator";
  public static final String NAME_DRAFT_REJECTED = "#draftRejected";
  public static final String NAME_FINAL_APPROVED_BY_ADMIN = "#finalApprovedByAdmin";
  public static final String NAME_FINAL_APPROVED_BY_OWNER = "#finalApprovedByOwner";
  public static final String NAME_FINAL_REJECTED = "#finalRejected";

  public static final String VALUE_OWNER_SUB = ":ownerSub";
  public static final String VALUE_EMOJI_ILLUSTRATOR = ":emojiIllustrator";
  public static final String VALUE_FROM_STATUS = ":fromStatus";
  public static final String VALUE_TO_STATUS = ":toStatus";
  public static final String VALUE_REJECTED = ":rejected";
  public static final String VALUE_REASON = ":reason";
  public static final String VALUE_NAME = ":name";
  public static final String VALUE_DESCRIPTION = ":description";
  public static final String VALUE_DETAILS = ":details";
  public static final String VALUE_MEME_EMOJI_IMAGE_REFS = ":memeEmojiImageRefs";
  public static final String VALUE_FEE = ":fee";
  public static final String VALUE_UPDATED_AT = ":updatedAt";
  public static final String VALUE_NULL = ":null";
  public static final String VALUE_FALSE = ":false";
  public static final String VALUE_TRUE = ":true";
  public static final String VALUE_VER_INC = ":verInc";
  public static final String VALUE_FINAL_PENDING = ":finalPending";
  public static final String VALUE_IS_DELETED = ":isDeleted";
  public static final String VALUE_STATUS = ":status";

  public static final String CONDITION_ATTRIBUTE_NOT_EXISTS_ID =
      "attribute_not_exists(" + FIELD_ID + ")";

  public static final String FILTER_IS_NOT_DELETED =
      NAME_IS_DELETED + " = " + VALUE_IS_DELETED;

  public static final String FILTER_MINE_WITH_STATUS =
      NAME_STATUS + " = " + VALUE_STATUS + " AND " + NAME_IS_DELETED + " = " + VALUE_IS_DELETED;

  public static final String PROJECTION_SUMMARY =
      String.join(
          ", ",
          NAME_ID,
          NAME_MEME_ID,
          NAME_EMOJI_ID,
          NAME_NAME,
          NAME_DESCRIPTION,
          NAME_MEME_EMOJI_IMAGE_REFS,
          NAME_STATUS,
          NAME_CREATED_AT);

  public static final String STATUS_DRAFT_REJECTED = "DRAFT_REJECTED";
  public static final String STATUS_FINAL_REJECTED = "FINAL_REJECTED";
  public static final String STATUS_FINAL_PENDING = "FINAL_PENDING";

  public static final String CREATE_MEME_EMOJI =
      "SET "
          + NAME_STATUS + " = " + VALUE_FINAL_PENDING + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + ", "
          + NAME_MEME_EMOJI_IMAGE_REFS + " = " + VALUE_MEME_EMOJI_IMAGE_REFS + ", "
          + NAME_FEE + " = " + VALUE_FEE + ", "
          + NAME_REASON + " = " + VALUE_NULL + ", "
          + NAME_IS_DELETED + " = " + VALUE_FALSE + ", "
          + NAME_DELETED_AT + " = " + VALUE_NULL + ", "
          + NAME_FINAL_APPROVED_BY_ADMIN + " = " + VALUE_FALSE + ", "
          + NAME_FINAL_APPROVED_BY_OWNER + " = " + VALUE_FALSE + ", "
          + NAME_FINAL_REJECTED + " = " + VALUE_FALSE + " "
          + "ADD " + NAME_VER + " " + VALUE_VER_INC;

  public static final String PATCH_MEME_EMOJI =
      "SET "
          + NAME_NAME + " = " + VALUE_NAME + ", "
          + NAME_DESCRIPTION + " = " + VALUE_DESCRIPTION + ", "
          + NAME_DETAILS + " = " + VALUE_DETAILS + ", "
          + NAME_MEME_EMOJI_IMAGE_REFS + " = " + VALUE_MEME_EMOJI_IMAGE_REFS + ", "
          + NAME_REASON + " = " + VALUE_NULL + ", "
          + NAME_STATUS + " = " + VALUE_TO_STATUS + ", "
          + NAME_DRAFT_APPROVED_BY_ADMIN + " = " + VALUE_FALSE + ", "
          + NAME_DRAFT_APPROVED_BY_ILLUSTRATOR + " = " + VALUE_FALSE + ", "
          + NAME_DRAFT_REJECTED + " = " + VALUE_FALSE + ", "
          + NAME_FINAL_APPROVED_BY_ADMIN + " = " + VALUE_FALSE + ", "
          + NAME_FINAL_APPROVED_BY_OWNER + " = " + VALUE_FALSE + ", "
          + NAME_FINAL_REJECTED + " = " + VALUE_FALSE + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + " "
          + "ADD " + NAME_VER + " " + VALUE_VER_INC;

  public static final String PATCH_FINAL_IMAGE =
      "SET "
          + NAME_MEME_EMOJI_IMAGE_REFS + " = " + VALUE_MEME_EMOJI_IMAGE_REFS + ", "
          + NAME_STATUS + " = " + VALUE_TO_STATUS + ", "
          + NAME_REASON + " = " + VALUE_REASON + ", "
          + NAME_FINAL_APPROVED_BY_ADMIN + " = " + VALUE_FALSE + ", "
          + NAME_FINAL_APPROVED_BY_OWNER + " = " + VALUE_FALSE + ", "
          + NAME_FINAL_REJECTED + " = " + VALUE_REJECTED + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + " "
          + "ADD " + NAME_VER + " " + VALUE_VER_INC;

  public static final String SOFT_DELETE_MEME_EMOJI =
      "SET "
          + NAME_IS_DELETED + " = " + VALUE_TRUE + ", "
          + NAME_DELETED_AT + " = " + VALUE_UPDATED_AT + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + " "
          + "ADD " + NAME_VER + " " + VALUE_VER_INC;

  public static final String RESTORE_MEME_EMOJI =
      "SET "
          + NAME_IS_DELETED + " = " + VALUE_FALSE + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + " "
          + "REMOVE " + NAME_DELETED_AT + " "
          + "ADD " + NAME_VER + " " + VALUE_VER_INC;

  public static final String CONDITION_CREATE_MEME_EMOJI =
      "attribute_exists(" + FIELD_ID + ") AND "
          + NAME_EMOJI_ILLUSTRATOR + " = " + VALUE_EMOJI_ILLUSTRATOR + " AND "
          + NAME_STATUS + " = " + VALUE_FROM_STATUS + " AND "
          + NAME_FINAL_REJECTED + " = " + VALUE_FALSE;

  public static final String CONDITION_PATCH_MEME_EMOJI =
      "attribute_exists(" + FIELD_ID + ") AND "
          + NAME_OWNER_SUB + " = " + VALUE_OWNER_SUB + " AND "
          + NAME_IS_DELETED + " = " + VALUE_FALSE;

  public static final String CONDITION_PATCH_FINAL_IMAGE =
      "attribute_exists(" + FIELD_ID + ") AND "
          + NAME_STATUS + " = " + VALUE_FROM_STATUS + " AND "
          + NAME_IS_DELETED + " = " + VALUE_FALSE;

  public static final String CONDITION_SOFT_DELETE_MEME_EMOJI =
      "attribute_exists(" + FIELD_ID + ") AND "
          + NAME_IS_DELETED + " = " + VALUE_FALSE;

  public static final String CONDITION_RESTORE_MEME_EMOJI =
      "attribute_exists(" + FIELD_ID + ") AND "
          + NAME_IS_DELETED + " = " + VALUE_TRUE;

  public static final Map<String, String> SUMMARY_EXPRESSION_ATTRIBUTE_NAMES = Map.of(
      NAME_ID, FIELD_ID,
      NAME_MEME_ID, FIELD_MEME_ID,
      NAME_EMOJI_ID, FIELD_EMOJI_ID,
      NAME_NAME, FIELD_NAME,
      NAME_DESCRIPTION, FIELD_DESCRIPTION,
      NAME_MEME_EMOJI_IMAGE_REFS, FIELD_MEME_EMOJI_IMAGE_REFS,
      NAME_OWNER_SUB, FIELD_OWNER_SUB,
      NAME_STATUS, FIELD_STATUS,
      NAME_CREATED_AT, FIELD_CREATED_AT,
      NAME_IS_DELETED, FIELD_IS_DELETED
  );

  public static final Map<String, String> CREATE_EXPRESSION_ATTRIBUTE_NAMES = Map.ofEntries(
      Map.entry(NAME_OWNER_SUB, FIELD_OWNER_SUB),
      Map.entry(NAME_EMOJI_ILLUSTRATOR, FIELD_EMOJI_ILLUSTRATOR),
      Map.entry(NAME_UPDATED_AT, FIELD_UPDATED_AT),
      Map.entry(NAME_MEME_EMOJI_IMAGE_REFS, FIELD_MEME_EMOJI_IMAGE_REFS),
      Map.entry(NAME_FEE, FIELD_FEE),
      Map.entry(NAME_REASON, FIELD_REASON),
      Map.entry(NAME_IS_DELETED, FIELD_IS_DELETED),
      Map.entry(NAME_DELETED_AT, FIELD_DELETED_AT),
      Map.entry(NAME_STATUS, FIELD_STATUS),
      Map.entry(NAME_VER, FIELD_VER),
      Map.entry(NAME_FINAL_APPROVED_BY_ADMIN, FIELD_FINAL_APPROVED_BY_ADMIN),
      Map.entry(NAME_FINAL_APPROVED_BY_OWNER, FIELD_FINAL_APPROVED_BY_OWNER),
      Map.entry(NAME_FINAL_REJECTED, FIELD_FINAL_REJECTED)
  );

  public static final Map<String, String> PATCH_EXPRESSION_ATTRIBUTE_NAMES = Map.ofEntries(
      Map.entry(NAME_NAME, FIELD_NAME),
      Map.entry(NAME_DESCRIPTION, FIELD_DESCRIPTION),
      Map.entry(NAME_DETAILS, FIELD_DETAILS),
      Map.entry(NAME_MEME_EMOJI_IMAGE_REFS, FIELD_MEME_EMOJI_IMAGE_REFS),
      Map.entry(NAME_REASON, FIELD_REASON),
      Map.entry(NAME_STATUS, FIELD_STATUS),
      Map.entry(NAME_UPDATED_AT, FIELD_UPDATED_AT),
      Map.entry(NAME_OWNER_SUB, FIELD_OWNER_SUB),
      Map.entry(NAME_IS_DELETED, FIELD_IS_DELETED),
      Map.entry(NAME_VER, FIELD_VER),
      Map.entry(NAME_DRAFT_APPROVED_BY_ADMIN, FIELD_DRAFT_APPROVED_BY_ADMIN),
      Map.entry(NAME_DRAFT_APPROVED_BY_ILLUSTRATOR, FIELD_DRAFT_APPROVED_BY_ILLUSTRATOR),
      Map.entry(NAME_DRAFT_REJECTED, FIELD_DRAFT_REJECTED),
      Map.entry(NAME_FINAL_APPROVED_BY_ADMIN, FIELD_FINAL_APPROVED_BY_ADMIN),
      Map.entry(NAME_FINAL_APPROVED_BY_OWNER, FIELD_FINAL_APPROVED_BY_OWNER),
      Map.entry(NAME_FINAL_REJECTED, FIELD_FINAL_REJECTED)
  );

  public static final Map<String, String> PATCH_FINAL_IMAGE_EXPRESSION_ATTRIBUTE_NAMES =
      Map.ofEntries(
          Map.entry(NAME_MEME_EMOJI_IMAGE_REFS, FIELD_MEME_EMOJI_IMAGE_REFS),
          Map.entry(NAME_STATUS, FIELD_STATUS),
          Map.entry(NAME_REASON, FIELD_REASON),
          Map.entry(NAME_FINAL_APPROVED_BY_ADMIN, FIELD_FINAL_APPROVED_BY_ADMIN),
          Map.entry(NAME_FINAL_APPROVED_BY_OWNER, FIELD_FINAL_APPROVED_BY_OWNER),
          Map.entry(NAME_FINAL_REJECTED, FIELD_FINAL_REJECTED),
          Map.entry(NAME_UPDATED_AT, FIELD_UPDATED_AT),
          Map.entry(NAME_IS_DELETED, FIELD_IS_DELETED),
          Map.entry(NAME_VER, FIELD_VER)
      );

  public static final Map<String, String> SOFT_DELETE_EXPRESSION_ATTRIBUTE_NAMES = Map.ofEntries(
      Map.entry(NAME_OWNER_SUB, FIELD_OWNER_SUB),
      Map.entry(NAME_IS_DELETED, FIELD_IS_DELETED),
      Map.entry(NAME_DELETED_AT, FIELD_DELETED_AT),
      Map.entry(NAME_UPDATED_AT, FIELD_UPDATED_AT),
      Map.entry(NAME_VER, FIELD_VER)
  );

  public static final Map<String, String> RESTORE_EXPRESSION_ATTRIBUTE_NAMES = Map.ofEntries(
      Map.entry(NAME_OWNER_SUB, FIELD_OWNER_SUB),
      Map.entry(NAME_IS_DELETED, FIELD_IS_DELETED),
      Map.entry(NAME_DELETED_AT, FIELD_DELETED_AT),
      Map.entry(NAME_UPDATED_AT, FIELD_UPDATED_AT),
      Map.entry(NAME_VER, FIELD_VER)
  );

  public static final Map<String, String> APPROVE_REJECT_COMMON_NAMES = Map.ofEntries(
      Map.entry(NAME_STATUS, FIELD_STATUS),
      Map.entry(NAME_UPDATED_AT, FIELD_UPDATED_AT),
      Map.entry(NAME_MEME_EMOJI_IMAGE_REFS, FIELD_MEME_EMOJI_IMAGE_REFS),
      Map.entry(NAME_VER, FIELD_VER),
      Map.entry(NAME_REASON, FIELD_REASON),
      Map.entry(NAME_DRAFT_APPROVED_BY_ADMIN, FIELD_DRAFT_APPROVED_BY_ADMIN),
      Map.entry(NAME_DRAFT_APPROVED_BY_ILLUSTRATOR, FIELD_DRAFT_APPROVED_BY_ILLUSTRATOR),
      Map.entry(NAME_DRAFT_REJECTED, FIELD_DRAFT_REJECTED),
      Map.entry(NAME_FINAL_APPROVED_BY_ADMIN, FIELD_FINAL_APPROVED_BY_ADMIN),
      Map.entry(NAME_FINAL_APPROVED_BY_OWNER, FIELD_FINAL_APPROVED_BY_OWNER),
      Map.entry(NAME_FINAL_REJECTED, FIELD_FINAL_REJECTED)
  );

  public static final String UPDATE_APPROVE_DRAFT_BY_ADMIN =
      "SET "
          + NAME_DRAFT_APPROVED_BY_ADMIN + " = " + VALUE_TRUE + ", "
          + NAME_STATUS + " = " + VALUE_TO_STATUS + ", "
          + NAME_REASON + " = " + VALUE_NULL + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + " "
          + "ADD " + NAME_VER + " " + VALUE_VER_INC;

  public static final String UPDATE_APPROVE_DRAFT_BY_ILLUSTRATOR =
      "SET "
          + NAME_DRAFT_APPROVED_BY_ILLUSTRATOR + " = " + VALUE_TRUE + ", "
          + NAME_STATUS + " = " + VALUE_TO_STATUS + ", "
          + NAME_REASON + " = " + VALUE_NULL + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + " "
          + "ADD " + NAME_VER + " " + VALUE_VER_INC;

  public static final String UPDATE_REJECT_DRAFT =
      "SET "
          + NAME_DRAFT_REJECTED + " = " + VALUE_TRUE + ", "
          + NAME_STATUS + " = " + VALUE_REJECTED + ", "
          + NAME_REASON + " = " + VALUE_REASON + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + " "
          + "ADD " + NAME_VER + " " + VALUE_VER_INC;

  public static final String UPDATE_APPROVE_FINAL_BY_ADMIN =
      "SET "
          + NAME_FINAL_APPROVED_BY_ADMIN + " = " + VALUE_TRUE + ", "
          + NAME_STATUS + " = " + VALUE_TO_STATUS + ", "
          + NAME_REASON + " = " + VALUE_NULL + ", "
          + NAME_MEME_EMOJI_IMAGE_REFS + " = " + VALUE_MEME_EMOJI_IMAGE_REFS + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + " "
          + "ADD " + NAME_VER + " " + VALUE_VER_INC;

  public static final String UPDATE_APPROVE_FINAL_BY_OWNER =
      "SET "
          + NAME_FINAL_APPROVED_BY_OWNER + " = " + VALUE_TRUE + ", "
          + NAME_STATUS + " = " + VALUE_TO_STATUS + ", "
          + NAME_REASON + " = " + VALUE_NULL + ", "
          + NAME_MEME_EMOJI_IMAGE_REFS + " = " + VALUE_MEME_EMOJI_IMAGE_REFS + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + " "
          + "ADD " + NAME_VER + " " + VALUE_VER_INC;

  public static final String UPDATE_REJECT_FINAL =
      "SET "
          + NAME_FINAL_REJECTED + " = " + VALUE_TRUE + ", "
          + NAME_STATUS + " = " + VALUE_REJECTED + ", "
          + NAME_REASON + " = " + VALUE_REASON + ", "
          + NAME_MEME_EMOJI_IMAGE_REFS + " = " + VALUE_MEME_EMOJI_IMAGE_REFS + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + " "
          + "ADD " + NAME_VER + " " + VALUE_VER_INC;

  public static final String CONDITION_DRAFT_APPROVE_BY_ADMIN =
      "attribute_exists(" + FIELD_ID + ") AND "
          + NAME_STATUS + " = " + VALUE_FROM_STATUS + " AND "
          + NAME_DRAFT_REJECTED + " = " + VALUE_FALSE + " AND "
          + NAME_DRAFT_APPROVED_BY_ADMIN + " = " + VALUE_FALSE;

  public static final String CONDITION_DRAFT_APPROVE_BY_ILLUSTRATOR =
      "attribute_exists(" + FIELD_ID + ") AND "
          + NAME_STATUS + " = " + VALUE_FROM_STATUS + " AND "
          + NAME_DRAFT_REJECTED + " = " + VALUE_FALSE + " AND "
          + NAME_DRAFT_APPROVED_BY_ILLUSTRATOR + " = " + VALUE_FALSE;

  public static final String CONDITION_DRAFT_REJECT =
      "attribute_exists(" + FIELD_ID + ") AND "
          + NAME_STATUS + " = " + VALUE_FROM_STATUS + " AND "
          + NAME_DRAFT_REJECTED + " = " + VALUE_FALSE;

  public static final String CONDITION_FINAL_APPROVE_BY_ADMIN =
      "attribute_exists(" + FIELD_ID + ") AND "
          + NAME_STATUS + " = " + VALUE_FROM_STATUS + " AND "
          + NAME_FINAL_REJECTED + " = " + VALUE_FALSE + " AND "
          + NAME_FINAL_APPROVED_BY_ADMIN + " = " + VALUE_FALSE;

  public static final String CONDITION_FINAL_APPROVE_BY_OWNER =
      "attribute_exists(" + FIELD_ID + ") AND "
          + NAME_STATUS + " = " + VALUE_FROM_STATUS + " AND "
          + NAME_FINAL_REJECTED + " = " + VALUE_FALSE + " AND "
          + NAME_FINAL_APPROVED_BY_OWNER + " = " + VALUE_FALSE;

  public static final String CONDITION_FINAL_REJECT =
      "attribute_exists(" + FIELD_ID + ") AND "
          + NAME_STATUS + " = " + VALUE_FROM_STATUS + " AND "
          + NAME_FINAL_REJECTED + " = " + VALUE_FALSE;
}

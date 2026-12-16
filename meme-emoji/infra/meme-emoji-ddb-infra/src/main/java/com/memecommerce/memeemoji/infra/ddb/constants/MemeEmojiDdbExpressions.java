package com.memecommerce.memeemoji.infra.ddb.constants;

import com.memecommerce.memeemoji.infra.ddb.schema.MemeEmojiDdbSchema;
import java.util.LinkedHashMap;
import java.util.Map;

public final class MemeEmojiDdbExpressions {

  private MemeEmojiDdbExpressions() {
  }

  public static String conditionAttributeNotExistsId() {
    return "attribute_not_exists(" + MemeEmojiDdbSchema.FIELD_ID + ")";
  }

  public static String conditionCreateDraft() {
    return "attribute_not_exists(" + MemeEmojiDdbTokens.NAME_ID + ")";
  }

  public static String filterIsNotDeleted() {
    return MemeEmojiDdbTokens.NAME_IS_DELETED + " = " + MemeEmojiDdbTokens.VALUE_IS_DELETED;
  }

  public static String filterMineWithStatus() {
    return MemeEmojiDdbTokens.NAME_STATUS + " = " + MemeEmojiDdbTokens.VALUE_STATUS
        + " AND " + MemeEmojiDdbTokens.NAME_IS_DELETED + " = "
        + MemeEmojiDdbTokens.VALUE_IS_DELETED;
  }

  public static String keyConditionOwnerSub() {
    return MemeEmojiDdbTokens.NAME_OWNER_SUB + " = " + MemeEmojiDdbTokens.VALUE_OWNER_SUB;
  }

  public static String keyConditionStatus() {
    return MemeEmojiDdbTokens.NAME_STATUS + " = " + MemeEmojiDdbTokens.VALUE_STATUS;
  }

  public static String projectionSummary() {
    return String.join(
        ", ",
        MemeEmojiDdbTokens.NAME_ID,
        MemeEmojiDdbTokens.NAME_MEME_ID,
        MemeEmojiDdbTokens.NAME_EMOJI_ID,
        MemeEmojiDdbTokens.NAME_NAME,
        MemeEmojiDdbTokens.NAME_DESCRIPTION,
        MemeEmojiDdbTokens.NAME_MEME_EMOJI_IMAGE_REFS,
        MemeEmojiDdbTokens.NAME_STATUS,
        MemeEmojiDdbTokens.NAME_CREATED_AT
    );
  }

  public static String updateCreateMemeEmoji() {
    return "SET "
        + MemeEmojiDdbTokens.NAME_STATUS + " = " + MemeEmojiDdbTokens.VALUE_TO_STATUS
        + ", " + MemeEmojiDdbTokens.NAME_FINAL_STAGE + " = "
        + MemeEmojiDdbTokens.VALUE_FINAL_STAGE
        + ", " + MemeEmojiDdbTokens.NAME_UPDATED_AT + " = " + MemeEmojiDdbTokens.VALUE_UPDATED_AT
        + ", " + MemeEmojiDdbTokens.NAME_MEME_EMOJI_IMAGE_REFS + " = "
        + MemeEmojiDdbTokens.VALUE_MEME_EMOJI_IMAGE_REFS
        + ", " + MemeEmojiDdbTokens.NAME_FEE + " = " + MemeEmojiDdbTokens.VALUE_FEE
        + ", " + MemeEmojiDdbTokens.NAME_COMMISSION_REJECT_REASON + " = " + MemeEmojiDdbTokens.VALUE_NULL
        + ", " + MemeEmojiDdbTokens.NAME_IS_DELETED + " = " + MemeEmojiDdbTokens.VALUE_FALSE
        + ", " + MemeEmojiDdbTokens.NAME_DELETED_AT + " = " + MemeEmojiDdbTokens.VALUE_NULL
        + ", " + MemeEmojiDdbTokens.NAME_FINAL_APPROVED_BY_ADMIN + " = "
        + MemeEmojiDdbTokens.VALUE_FALSE
        + ", " + MemeEmojiDdbTokens.NAME_FINAL_APPROVED_BY_OWNER + " = "
        + MemeEmojiDdbTokens.VALUE_FALSE
        + ", " + MemeEmojiDdbTokens.NAME_FINAL_REJECTED + " = "
        + MemeEmojiDdbTokens.VALUE_FALSE
        + " ADD " + MemeEmojiDdbTokens.NAME_VER + " " + MemeEmojiDdbTokens.VALUE_VER_INC;
  }

  public static String updatePatchMemeEmoji() {
    return "SET "
        + MemeEmojiDdbTokens.NAME_NAME + " = " + MemeEmojiDdbTokens.VALUE_NAME
        + ", " + MemeEmojiDdbTokens.NAME_DESCRIPTION + " = "
        + MemeEmojiDdbTokens.VALUE_DESCRIPTION
        + ", " + MemeEmojiDdbTokens.NAME_DETAILS + " = " + MemeEmojiDdbTokens.VALUE_DETAILS
        + ", " + MemeEmojiDdbTokens.NAME_PRICE + " = " + MemeEmojiDdbTokens.VALUE_PRICE
        + ", " + MemeEmojiDdbTokens.NAME_TAGS + " = " + MemeEmojiDdbTokens.VALUE_TAGS
        + ", " + MemeEmojiDdbTokens.NAME_SEARCHABLE + " = "
        + MemeEmojiDdbTokens.VALUE_SEARCHABLE
        + ", " + MemeEmojiDdbTokens.NAME_SALE_START_AT + " = "
        + MemeEmojiDdbTokens.VALUE_SALE_START_AT
        + ", " + MemeEmojiDdbTokens.NAME_SALE_END_AT + " = "
        + MemeEmojiDdbTokens.VALUE_SALE_END_AT
        + ", " + MemeEmojiDdbTokens.NAME_COMMISSION_REJECT_REASON + " = " + MemeEmojiDdbTokens.VALUE_NULL
        + ", " + MemeEmojiDdbTokens.NAME_STATUS + " = " + MemeEmojiDdbTokens.VALUE_TO_STATUS
        + ", " + MemeEmojiDdbTokens.NAME_REVIEW_STAGE + " = "
        + MemeEmojiDdbTokens.VALUE_REVIEW_STAGE
        + ", " + MemeEmojiDdbTokens.NAME_DRAFT_APPROVED_BY_ADMIN + " = "
        + MemeEmojiDdbTokens.VALUE_FALSE
        + ", " + MemeEmojiDdbTokens.NAME_DRAFT_APPROVED_BY_ILLUSTRATOR + " = "
        + MemeEmojiDdbTokens.VALUE_FALSE
        + ", " + MemeEmojiDdbTokens.NAME_DRAFT_REJECTED + " = "
        + MemeEmojiDdbTokens.VALUE_FALSE
        + ", " + MemeEmojiDdbTokens.NAME_FINAL_APPROVED_BY_ADMIN + " = "
        + MemeEmojiDdbTokens.VALUE_FALSE
        + ", " + MemeEmojiDdbTokens.NAME_FINAL_APPROVED_BY_OWNER + " = "
        + MemeEmojiDdbTokens.VALUE_FALSE
        + ", " + MemeEmojiDdbTokens.NAME_FINAL_REJECTED + " = "
        + MemeEmojiDdbTokens.VALUE_FALSE
        + ", " + MemeEmojiDdbTokens.NAME_UPDATED_AT + " = "
        + MemeEmojiDdbTokens.VALUE_UPDATED_AT
        + " ADD " + MemeEmojiDdbTokens.NAME_VER + " " + MemeEmojiDdbTokens.VALUE_VER_INC;
  }

  public static String updatePatchFinalImage() {
    return "SET "
        + MemeEmojiDdbTokens.NAME_MEME_EMOJI_IMAGE_REFS + " = "
        + MemeEmojiDdbTokens.VALUE_MEME_EMOJI_IMAGE_REFS
        + ", " + MemeEmojiDdbTokens.NAME_STATUS + " = " + MemeEmojiDdbTokens.VALUE_TO_STATUS
        + ", " + MemeEmojiDdbTokens.NAME_FINAL_STAGE + " = "
        + MemeEmojiDdbTokens.VALUE_FINAL_STAGE
        + ", " + MemeEmojiDdbTokens.NAME_REVIEW_STAGE + " = "
        + MemeEmojiDdbTokens.VALUE_REVIEW_STAGE
        + ", " + MemeEmojiDdbTokens.NAME_COMMISSION_REJECT_REASON + " = " + MemeEmojiDdbTokens.VALUE_COMMISSION_REJECT_REASON
        + ", " + MemeEmojiDdbTokens.NAME_FINAL_APPROVED_BY_ADMIN + " = "
        + MemeEmojiDdbTokens.VALUE_FALSE
        + ", " + MemeEmojiDdbTokens.NAME_FINAL_APPROVED_BY_OWNER + " = "
        + MemeEmojiDdbTokens.VALUE_FALSE
        + ", " + MemeEmojiDdbTokens.NAME_FINAL_REJECTED + " = "
        + MemeEmojiDdbTokens.VALUE_REJECTED
        + ", " + MemeEmojiDdbTokens.NAME_UPDATED_AT + " = "
        + MemeEmojiDdbTokens.VALUE_UPDATED_AT
        + " ADD " + MemeEmojiDdbTokens.NAME_VER + " " + MemeEmojiDdbTokens.VALUE_VER_INC;
  }

  public static String updateSoftDeleteMemeEmoji() {
    return "SET "
        + MemeEmojiDdbTokens.NAME_IS_DELETED + " = " + MemeEmojiDdbTokens.VALUE_TRUE
        + ", " + MemeEmojiDdbTokens.NAME_DELETED_AT + " = "
        + MemeEmojiDdbTokens.VALUE_UPDATED_AT
        + ", " + MemeEmojiDdbTokens.NAME_UPDATED_AT + " = "
        + MemeEmojiDdbTokens.VALUE_UPDATED_AT
        + " ADD " + MemeEmojiDdbTokens.NAME_VER + " " + MemeEmojiDdbTokens.VALUE_VER_INC;
  }

  public static String updateRestoreMemeEmoji() {
    return "SET "
        + MemeEmojiDdbTokens.NAME_IS_DELETED + " = " + MemeEmojiDdbTokens.VALUE_FALSE
        + ", " + MemeEmojiDdbTokens.NAME_UPDATED_AT + " = "
        + MemeEmojiDdbTokens.VALUE_UPDATED_AT
        + " REMOVE " + MemeEmojiDdbTokens.NAME_DELETED_AT
        + " ADD " + MemeEmojiDdbTokens.NAME_VER + " " + MemeEmojiDdbTokens.VALUE_VER_INC;
  }

  public static String updateRefundMemeEmoji() {
    return "SET "
        + MemeEmojiDdbTokens.NAME_REFUND_REASON + " = " + MemeEmojiDdbTokens.VALUE_REFUND_REASON
        + ", "
        + MemeEmojiDdbTokens.NAME_UPDATED_AT + " = " + MemeEmojiDdbTokens.VALUE_UPDATED_AT
        + " ADD " + MemeEmojiDdbTokens.NAME_VER + " " + MemeEmojiDdbTokens.VALUE_VER_INC;
  }

  public static String conditionExistId() {
    return "attribute_exists(" + MemeEmojiDdbSchema.FIELD_ID + ")";
  }

  public static String conditionRefundMemeEmoji() {
    return "attribute_exists(" + MemeEmojiDdbSchema.FIELD_ID + ")"
        + " AND " + MemeEmojiDdbTokens.NAME_IS_DELETED + " = "
        + MemeEmojiDdbTokens.VALUE_FALSE
        + " AND " + MemeEmojiDdbTokens.NAME_VER + " = "
        + MemeEmojiDdbTokens.VALUE_EXPECTED_VER
        + " AND attribute_not_exists("
        + MemeEmojiDdbTokens.NAME_REFUND_REASON
        + ")";
  }

  public static String conditionCreateMemeEmoji() {
    return "attribute_exists(" + MemeEmojiDdbSchema.FIELD_ID + ")"
        + " AND " + MemeEmojiDdbTokens.NAME_EMOJI_ILLUSTRATOR + " = "
        + MemeEmojiDdbTokens.VALUE_EMOJI_ILLUSTRATOR
        + " AND " + MemeEmojiDdbTokens.NAME_STATUS + " = "
        + MemeEmojiDdbTokens.VALUE_FROM_STATUS
        + " AND " + MemeEmojiDdbTokens.NAME_FINAL_REJECTED + " = "
        + MemeEmojiDdbTokens.VALUE_FALSE;
  }

  public static String conditionPatchMemeEmoji() {
    return "attribute_exists(" + MemeEmojiDdbSchema.FIELD_ID + ")"
        + " AND " + MemeEmojiDdbTokens.NAME_OWNER_SUB + " = "
        + MemeEmojiDdbTokens.VALUE_OWNER_SUB
        + " AND " + MemeEmojiDdbTokens.NAME_IS_DELETED + " = "
        + MemeEmojiDdbTokens.VALUE_FALSE
        + " AND " + MemeEmojiDdbTokens.NAME_VER + " = "
        + MemeEmojiDdbTokens.VALUE_EXPECTED_VER;
  }

  public static String conditionPatchFinalImage() {
    return "attribute_exists(" + MemeEmojiDdbSchema.FIELD_ID + ")"
        + " AND " + MemeEmojiDdbTokens.NAME_STATUS + " = "
        + MemeEmojiDdbTokens.VALUE_FROM_STATUS
        + " AND " + MemeEmojiDdbTokens.NAME_IS_DELETED + " = "
        + MemeEmojiDdbTokens.VALUE_FALSE;
  }

  public static String conditionSoftDeleteMemeEmoji() {
    return "attribute_exists(" + MemeEmojiDdbSchema.FIELD_ID + ")"
        + " AND " + MemeEmojiDdbTokens.NAME_IS_DELETED + " = "
        + MemeEmojiDdbTokens.VALUE_FALSE;
  }

  public static String conditionRestoreMemeEmoji() {
    return "attribute_exists(" + MemeEmojiDdbSchema.FIELD_ID + ")"
        + " AND " + MemeEmojiDdbTokens.NAME_IS_DELETED + " = "
        + MemeEmojiDdbTokens.VALUE_TRUE;
  }

  public static String updateApproveDraftByAdmin() {
    return "SET "
        + MemeEmojiDdbTokens.NAME_DRAFT_APPROVED_BY_ADMIN + " = "
        + MemeEmojiDdbTokens.VALUE_TRUE
        + ", " + MemeEmojiDdbTokens.NAME_STATUS + " = " + MemeEmojiDdbTokens.VALUE_TO_STATUS
        + ", " + MemeEmojiDdbTokens.NAME_REVIEW_STAGE + " = "
        + MemeEmojiDdbTokens.VALUE_REVIEW_STAGE
        + ", " + MemeEmojiDdbTokens.NAME_COMMISSION_REJECT_REASON + " = " + MemeEmojiDdbTokens.VALUE_NULL
        + ", " + MemeEmojiDdbTokens.NAME_UPDATED_AT + " = "
        + MemeEmojiDdbTokens.VALUE_UPDATED_AT
        + " ADD " + MemeEmojiDdbTokens.NAME_VER + " " + MemeEmojiDdbTokens.VALUE_VER_INC;
  }

  public static String updateApproveDraftByIllustrator() {
    return "SET "
        + MemeEmojiDdbTokens.NAME_DRAFT_APPROVED_BY_ILLUSTRATOR + " = "
        + MemeEmojiDdbTokens.VALUE_TRUE
        + ", " + MemeEmojiDdbTokens.NAME_STATUS + " = " + MemeEmojiDdbTokens.VALUE_TO_STATUS
        + ", " + MemeEmojiDdbTokens.NAME_REVIEW_STAGE + " = "
        + MemeEmojiDdbTokens.VALUE_REVIEW_STAGE
        + ", " + MemeEmojiDdbTokens.NAME_COMMISSION_REJECT_REASON + " = " + MemeEmojiDdbTokens.VALUE_NULL
        + ", " + MemeEmojiDdbTokens.NAME_UPDATED_AT + " = "
        + MemeEmojiDdbTokens.VALUE_UPDATED_AT
        + " ADD " + MemeEmojiDdbTokens.NAME_VER + " " + MemeEmojiDdbTokens.VALUE_VER_INC;
  }

  public static String updateRejectDraft() {
    return "SET "
        + MemeEmojiDdbTokens.NAME_DRAFT_REJECTED + " = " + MemeEmojiDdbTokens.VALUE_TRUE
        + ", " + MemeEmojiDdbTokens.NAME_STATUS + " = " + MemeEmojiDdbTokens.VALUE_REJECTED
        + ", " + MemeEmojiDdbTokens.NAME_REVIEW_STAGE + " = "
        + MemeEmojiDdbTokens.VALUE_REVIEW_STAGE
        + ", " + MemeEmojiDdbTokens.NAME_COMMISSION_REJECT_REASON + " = " + MemeEmojiDdbTokens.VALUE_COMMISSION_REJECT_REASON
        + ", " + MemeEmojiDdbTokens.NAME_UPDATED_AT + " = "
        + MemeEmojiDdbTokens.VALUE_UPDATED_AT
        + " ADD " + MemeEmojiDdbTokens.NAME_VER + " " + MemeEmojiDdbTokens.VALUE_VER_INC;
  }

  public static String updateApproveFinalByAdmin() {
    return "SET "
        + MemeEmojiDdbTokens.NAME_FINAL_APPROVED_BY_ADMIN + " = "
        + MemeEmojiDdbTokens.VALUE_TRUE
        + ", " + MemeEmojiDdbTokens.NAME_STATUS + " = " + MemeEmojiDdbTokens.VALUE_TO_STATUS
        + ", " + MemeEmojiDdbTokens.NAME_FINAL_STAGE + " = "
        + MemeEmojiDdbTokens.VALUE_FINAL_STAGE
        + ", " + MemeEmojiDdbTokens.NAME_COMMISSION_REJECT_REASON + " = " + MemeEmojiDdbTokens.VALUE_NULL
        + ", " + MemeEmojiDdbTokens.NAME_MEME_EMOJI_IMAGE_REFS + " = "
        + MemeEmojiDdbTokens.VALUE_MEME_EMOJI_IMAGE_REFS
        + ", " + MemeEmojiDdbTokens.NAME_UPDATED_AT + " = "
        + MemeEmojiDdbTokens.VALUE_UPDATED_AT
        + " ADD " + MemeEmojiDdbTokens.NAME_VER + " " + MemeEmojiDdbTokens.VALUE_VER_INC;
  }

  public static String updateApproveFinalByOwner() {
    return "SET "
        + MemeEmojiDdbTokens.NAME_FINAL_APPROVED_BY_OWNER + " = "
        + MemeEmojiDdbTokens.VALUE_TRUE
        + ", " + MemeEmojiDdbTokens.NAME_STATUS + " = " + MemeEmojiDdbTokens.VALUE_TO_STATUS
        + ", " + MemeEmojiDdbTokens.NAME_FINAL_STAGE + " = "
        + MemeEmojiDdbTokens.VALUE_FINAL_STAGE
        + ", " + MemeEmojiDdbTokens.NAME_COMMISSION_REJECT_REASON + " = " + MemeEmojiDdbTokens.VALUE_NULL
        + ", " + MemeEmojiDdbTokens.NAME_MEME_EMOJI_IMAGE_REFS + " = "
        + MemeEmojiDdbTokens.VALUE_MEME_EMOJI_IMAGE_REFS
        + ", " + MemeEmojiDdbTokens.NAME_UPDATED_AT + " = "
        + MemeEmojiDdbTokens.VALUE_UPDATED_AT
        + " ADD " + MemeEmojiDdbTokens.NAME_VER + " " + MemeEmojiDdbTokens.VALUE_VER_INC;
  }

  public static String updateRejectFinal() {
    return "SET "
        + MemeEmojiDdbTokens.NAME_FINAL_REJECTED + " = " + MemeEmojiDdbTokens.VALUE_TRUE
        + ", " + MemeEmojiDdbTokens.NAME_STATUS + " = " + MemeEmojiDdbTokens.VALUE_REJECTED
        + ", " + MemeEmojiDdbTokens.NAME_FINAL_STAGE + " = "
        + MemeEmojiDdbTokens.VALUE_FINAL_STAGE
        + ", " + MemeEmojiDdbTokens.NAME_COMMISSION_REJECT_REASON + " = " + MemeEmojiDdbTokens.VALUE_COMMISSION_REJECT_REASON
        + ", " + MemeEmojiDdbTokens.NAME_MEME_EMOJI_IMAGE_REFS + " = "
        + MemeEmojiDdbTokens.VALUE_MEME_EMOJI_IMAGE_REFS
        + ", " + MemeEmojiDdbTokens.NAME_UPDATED_AT + " = "
        + MemeEmojiDdbTokens.VALUE_UPDATED_AT
        + " ADD " + MemeEmojiDdbTokens.NAME_VER + " " + MemeEmojiDdbTokens.VALUE_VER_INC;
  }

  public static String conditionDraftApproveByAdmin() {
    return "attribute_exists(" + MemeEmojiDdbSchema.FIELD_ID + ")"
        + " AND " + MemeEmojiDdbTokens.NAME_STATUS + " = "
        + MemeEmojiDdbTokens.VALUE_FROM_STATUS
        + " AND " + undecided(MemeEmojiDdbTokens.NAME_DRAFT_REJECTED)
        + " AND " + undecided(MemeEmojiDdbTokens.NAME_DRAFT_APPROVED_BY_ADMIN);
  }

  public static String conditionDraftApproveByIllustrator() {
    return "attribute_exists(" + MemeEmojiDdbSchema.FIELD_ID + ")"
        + " AND " + MemeEmojiDdbTokens.NAME_STATUS + " = "
        + MemeEmojiDdbTokens.VALUE_FROM_STATUS
        + " AND " + undecided(MemeEmojiDdbTokens.NAME_DRAFT_REJECTED)
        + " AND " + undecided(MemeEmojiDdbTokens.NAME_DRAFT_APPROVED_BY_ILLUSTRATOR);
  }

  public static String conditionDraftReject() {
    return "attribute_exists(" + MemeEmojiDdbSchema.FIELD_ID + ")"
        + " AND " + MemeEmojiDdbTokens.NAME_STATUS + " = "
        + MemeEmojiDdbTokens.VALUE_FROM_STATUS
        + " AND " + undecided(MemeEmojiDdbTokens.NAME_DRAFT_REJECTED);
  }

  public static String conditionFinalApproveByAdmin() {
    return "attribute_exists(" + MemeEmojiDdbSchema.FIELD_ID + ")"
        + " AND " + MemeEmojiDdbTokens.NAME_STATUS + " = "
        + MemeEmojiDdbTokens.VALUE_FROM_STATUS
        + " AND " + MemeEmojiDdbTokens.NAME_STATUS + " = "
        + MemeEmojiDdbTokens.VALUE_FINAL_OWNER_APPROVED
        + " AND " + undecided(MemeEmojiDdbTokens.NAME_FINAL_REJECTED)
        + " AND " + undecided(MemeEmojiDdbTokens.NAME_FINAL_APPROVED_BY_ADMIN);
  }

  public static String conditionFinalApproveByOwner() {
    return "attribute_exists(" + MemeEmojiDdbSchema.FIELD_ID + ")"
        + " AND " + MemeEmojiDdbTokens.NAME_STATUS + " = "
        + MemeEmojiDdbTokens.VALUE_FROM_STATUS
        + " AND " + MemeEmojiDdbTokens.NAME_STATUS + " = "
        + MemeEmojiDdbTokens.VALUE_FINAL_SUBMIT
        + " AND " + undecided(MemeEmojiDdbTokens.NAME_FINAL_REJECTED)
        + " AND " + undecided(MemeEmojiDdbTokens.NAME_FINAL_APPROVED_BY_OWNER);
  }

  public static String conditionFinalReject() {
    return "attribute_exists(" + MemeEmojiDdbSchema.FIELD_ID + ")"
        + " AND " + MemeEmojiDdbTokens.NAME_STATUS + " = "
        + MemeEmojiDdbTokens.VALUE_FROM_STATUS
        + " AND " + undecided(MemeEmojiDdbTokens.NAME_FINAL_REJECTED);
  }

  public static String updateApproveFinalByOwnerWithProductMetadata() {
    return "SET "
        + MemeEmojiDdbTokens.NAME_NAME + " = " + MemeEmojiDdbTokens.VALUE_NAME
        + ", " + MemeEmojiDdbTokens.NAME_DESCRIPTION + " = " + MemeEmojiDdbTokens.VALUE_DESCRIPTION
        + ", " + MemeEmojiDdbTokens.NAME_PRICE + " = " + MemeEmojiDdbTokens.VALUE_PRICE
        + ", " + MemeEmojiDdbTokens.NAME_SALE_START_AT + " = " + MemeEmojiDdbTokens.VALUE_SALE_START_AT
        + ", " + MemeEmojiDdbTokens.NAME_SALE_END_AT + " = " + MemeEmojiDdbTokens.VALUE_SALE_END_AT
        + ", " + MemeEmojiDdbTokens.NAME_TAGS + " = " + MemeEmojiDdbTokens.VALUE_TAGS
        + ", " + updateApproveFinalByOwner().substring("SET ".length());
  }

  private static String undecided(String fieldName) {
    return "(attribute_not_exists(" + fieldName + ") OR attribute_type(" + fieldName
        + ", " + MemeEmojiDdbTokens.VALUE_NULL_TYPE + ") OR " + fieldName + " = "
        + MemeEmojiDdbTokens.VALUE_FALSE + ")";
  }

  public static Map<String, String> namesForSummary() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(MemeEmojiDdbTokens.NAME_ID, MemeEmojiDdbSchema.FIELD_ID);
    names.put(MemeEmojiDdbTokens.NAME_MEME_ID, MemeEmojiDdbSchema.FIELD_MEME_ID);
    names.put(MemeEmojiDdbTokens.NAME_EMOJI_ID, MemeEmojiDdbSchema.FIELD_EMOJI_ID);
    names.put(MemeEmojiDdbTokens.NAME_NAME, MemeEmojiDdbSchema.FIELD_NAME);
    names.put(MemeEmojiDdbTokens.NAME_DESCRIPTION, MemeEmojiDdbSchema.FIELD_DESCRIPTION);
    names.put(
        MemeEmojiDdbTokens.NAME_MEME_EMOJI_IMAGE_REFS,
        MemeEmojiDdbSchema.FIELD_MEME_EMOJI_IMAGE_REFS
    );
    names.put(MemeEmojiDdbTokens.NAME_OWNER_SUB, MemeEmojiDdbSchema.FIELD_OWNER_SUB);
    names.put(MemeEmojiDdbTokens.NAME_STATUS, MemeEmojiDdbSchema.FIELD_STATUS);
    names.put(MemeEmojiDdbTokens.NAME_REVIEW_STAGE, MemeEmojiDdbSchema.FIELD_REVIEW_STAGE);
    names.put(MemeEmojiDdbTokens.NAME_CREATED_AT, MemeEmojiDdbSchema.FIELD_CREATED_AT);
    names.put(MemeEmojiDdbTokens.NAME_IS_DELETED, MemeEmojiDdbSchema.FIELD_IS_DELETED);
    return names;
  }

  /** StatusCreatedAtIndex 공개 조회에는 ownerSub·reviewStage 별칭이 사용되지 않는다. */
  public static Map<String, String> namesForPublicSummary() {
    Map<String, String> names = new LinkedHashMap<>(namesForSummary());
    names.remove(MemeEmojiDdbTokens.NAME_OWNER_SUB);
    names.remove(MemeEmojiDdbTokens.NAME_REVIEW_STAGE);
    return names;
  }

  public static Map<String, String> namesForReviewStageSummary() {
    Map<String, String> names = namesForPublicSummary();
    names.put(MemeEmojiDdbTokens.NAME_REVIEW_STAGE, MemeEmojiDdbSchema.FIELD_REVIEW_STAGE);
    return names;
  }

  public static Map<String, String> namesForFinalStageSummary() {
    Map<String, String> names = namesForPublicSummary();
    names.put(MemeEmojiDdbTokens.NAME_FINAL_STAGE, MemeEmojiDdbSchema.FIELD_FINAL_STAGE);
    return names;
  }

  /** OwnerSubCreatedAtIndex 조회에는 reviewStage 별칭이 사용되지 않는다. */
  public static Map<String, String> namesForMineSummary() {
    Map<String, String> names = new LinkedHashMap<>(namesForSummary());
    names.remove(MemeEmojiDdbTokens.NAME_REVIEW_STAGE);
    return names;
  }

  /** OwnerSubCreatedAtIndex 카운트에 실제로 사용되는 별칭만 제공한다. */
  public static Map<String, String> namesForOwnerCount() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(MemeEmojiDdbTokens.NAME_OWNER_SUB, MemeEmojiDdbSchema.FIELD_OWNER_SUB);
    names.put(MemeEmojiDdbTokens.NAME_IS_DELETED, MemeEmojiDdbSchema.FIELD_IS_DELETED);
    return names;
  }

  public static Map<String, String> namesForCreateMemeEmoji() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(MemeEmojiDdbTokens.NAME_OWNER_SUB, MemeEmojiDdbSchema.FIELD_OWNER_SUB);
    names.put(
        MemeEmojiDdbTokens.NAME_EMOJI_ILLUSTRATOR,
        MemeEmojiDdbSchema.FIELD_EMOJI_ILLUSTRATOR
    );
    names.put(MemeEmojiDdbTokens.NAME_UPDATED_AT, MemeEmojiDdbSchema.FIELD_UPDATED_AT);
    names.put(
        MemeEmojiDdbTokens.NAME_MEME_EMOJI_IMAGE_REFS,
        MemeEmojiDdbSchema.FIELD_MEME_EMOJI_IMAGE_REFS
    );
    names.put(MemeEmojiDdbTokens.NAME_FEE, MemeEmojiDdbSchema.FIELD_FEE);
    names.put(MemeEmojiDdbTokens.NAME_COMMISSION_REJECT_REASON, MemeEmojiDdbSchema.FIELD_COMMISSION_REJECT_REASON);
    names.put(MemeEmojiDdbTokens.NAME_IS_DELETED, MemeEmojiDdbSchema.FIELD_IS_DELETED);
    names.put(MemeEmojiDdbTokens.NAME_DELETED_AT, MemeEmojiDdbSchema.FIELD_DELETED_AT);
    names.put(MemeEmojiDdbTokens.NAME_STATUS, MemeEmojiDdbSchema.FIELD_STATUS);
    names.put(MemeEmojiDdbTokens.NAME_REVIEW_STAGE, MemeEmojiDdbSchema.FIELD_REVIEW_STAGE);
    names.put(MemeEmojiDdbTokens.NAME_FINAL_STAGE, MemeEmojiDdbSchema.FIELD_FINAL_STAGE);
    names.put(MemeEmojiDdbTokens.NAME_VER, MemeEmojiDdbSchema.FIELD_VER);
    names.put(
        MemeEmojiDdbTokens.NAME_FINAL_APPROVED_BY_ADMIN,
        MemeEmojiDdbSchema.FIELD_FINAL_APPROVED_BY_ADMIN
    );
    names.put(
        MemeEmojiDdbTokens.NAME_FINAL_APPROVED_BY_OWNER,
        MemeEmojiDdbSchema.FIELD_FINAL_APPROVED_BY_OWNER
    );
    names.put(
        MemeEmojiDdbTokens.NAME_FINAL_REJECTED,
        MemeEmojiDdbSchema.FIELD_FINAL_REJECTED
    );
    return names;
  }

  public static Map<String, String> namesForCreateDraft() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(MemeEmojiDdbTokens.NAME_ID, MemeEmojiDdbSchema.FIELD_ID);
    return names;
  }

  public static Map<String, String> namesForPatchMemeEmoji() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(MemeEmojiDdbTokens.NAME_NAME, MemeEmojiDdbSchema.FIELD_NAME);
    names.put(MemeEmojiDdbTokens.NAME_DESCRIPTION, MemeEmojiDdbSchema.FIELD_DESCRIPTION);
    names.put(MemeEmojiDdbTokens.NAME_DETAILS, MemeEmojiDdbSchema.FIELD_DETAILS);
    names.put(MemeEmojiDdbTokens.NAME_PRICE, MemeEmojiDdbSchema.FIELD_PRICE);
    names.put(MemeEmojiDdbTokens.NAME_TAGS, MemeEmojiDdbSchema.FIELD_TAGS);
    names.put(MemeEmojiDdbTokens.NAME_SEARCHABLE, MemeEmojiDdbSchema.FIELD_SEARCHABLE);
    names.put(MemeEmojiDdbTokens.NAME_SALE_START_AT, MemeEmojiDdbSchema.FIELD_SALE_START_AT);
    names.put(MemeEmojiDdbTokens.NAME_SALE_END_AT, MemeEmojiDdbSchema.FIELD_SALE_END_AT);
    names.put(MemeEmojiDdbTokens.NAME_COMMISSION_REJECT_REASON, MemeEmojiDdbSchema.FIELD_COMMISSION_REJECT_REASON);
    names.put(MemeEmojiDdbTokens.NAME_STATUS, MemeEmojiDdbSchema.FIELD_STATUS);
    names.put(MemeEmojiDdbTokens.NAME_REVIEW_STAGE, MemeEmojiDdbSchema.FIELD_REVIEW_STAGE);
    names.put(MemeEmojiDdbTokens.NAME_UPDATED_AT, MemeEmojiDdbSchema.FIELD_UPDATED_AT);
    names.put(MemeEmojiDdbTokens.NAME_OWNER_SUB, MemeEmojiDdbSchema.FIELD_OWNER_SUB);
    names.put(MemeEmojiDdbTokens.NAME_IS_DELETED, MemeEmojiDdbSchema.FIELD_IS_DELETED);
    names.put(MemeEmojiDdbTokens.NAME_VER, MemeEmojiDdbSchema.FIELD_VER);
    names.put(
        MemeEmojiDdbTokens.NAME_DRAFT_APPROVED_BY_ADMIN,
        MemeEmojiDdbSchema.FIELD_DRAFT_APPROVED_BY_ADMIN
    );
    names.put(
        MemeEmojiDdbTokens.NAME_DRAFT_APPROVED_BY_ILLUSTRATOR,
        MemeEmojiDdbSchema.FIELD_DRAFT_APPROVED_BY_ILLUSTRATOR
    );
    names.put(MemeEmojiDdbTokens.NAME_DRAFT_REJECTED, MemeEmojiDdbSchema.FIELD_DRAFT_REJECTED);
    names.put(
        MemeEmojiDdbTokens.NAME_FINAL_APPROVED_BY_ADMIN,
        MemeEmojiDdbSchema.FIELD_FINAL_APPROVED_BY_ADMIN
    );
    names.put(
        MemeEmojiDdbTokens.NAME_FINAL_APPROVED_BY_OWNER,
        MemeEmojiDdbSchema.FIELD_FINAL_APPROVED_BY_OWNER
    );
    names.put(MemeEmojiDdbTokens.NAME_FINAL_REJECTED, MemeEmojiDdbSchema.FIELD_FINAL_REJECTED);
    return names;
  }

  public static Map<String, String> namesForPatchFinalImage() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(
        MemeEmojiDdbTokens.NAME_MEME_EMOJI_IMAGE_REFS,
        MemeEmojiDdbSchema.FIELD_MEME_EMOJI_IMAGE_REFS
    );
    names.put(MemeEmojiDdbTokens.NAME_STATUS, MemeEmojiDdbSchema.FIELD_STATUS);
    names.put(MemeEmojiDdbTokens.NAME_FINAL_STAGE, MemeEmojiDdbSchema.FIELD_FINAL_STAGE);
    names.put(MemeEmojiDdbTokens.NAME_REVIEW_STAGE, MemeEmojiDdbSchema.FIELD_REVIEW_STAGE);
    names.put(MemeEmojiDdbTokens.NAME_COMMISSION_REJECT_REASON, MemeEmojiDdbSchema.FIELD_COMMISSION_REJECT_REASON);
    names.put(
        MemeEmojiDdbTokens.NAME_FINAL_APPROVED_BY_ADMIN,
        MemeEmojiDdbSchema.FIELD_FINAL_APPROVED_BY_ADMIN
    );
    names.put(
        MemeEmojiDdbTokens.NAME_FINAL_APPROVED_BY_OWNER,
        MemeEmojiDdbSchema.FIELD_FINAL_APPROVED_BY_OWNER
    );
    names.put(MemeEmojiDdbTokens.NAME_FINAL_REJECTED, MemeEmojiDdbSchema.FIELD_FINAL_REJECTED);
    names.put(MemeEmojiDdbTokens.NAME_UPDATED_AT, MemeEmojiDdbSchema.FIELD_UPDATED_AT);
    names.put(MemeEmojiDdbTokens.NAME_IS_DELETED, MemeEmojiDdbSchema.FIELD_IS_DELETED);
    names.put(MemeEmojiDdbTokens.NAME_VER, MemeEmojiDdbSchema.FIELD_VER);
    return names;
  }

  public static Map<String, String> namesForSoftDelete() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(MemeEmojiDdbTokens.NAME_OWNER_SUB, MemeEmojiDdbSchema.FIELD_OWNER_SUB);
    names.put(MemeEmojiDdbTokens.NAME_IS_DELETED, MemeEmojiDdbSchema.FIELD_IS_DELETED);
    names.put(MemeEmojiDdbTokens.NAME_DELETED_AT, MemeEmojiDdbSchema.FIELD_DELETED_AT);
    names.put(MemeEmojiDdbTokens.NAME_UPDATED_AT, MemeEmojiDdbSchema.FIELD_UPDATED_AT);
    names.put(MemeEmojiDdbTokens.NAME_VER, MemeEmojiDdbSchema.FIELD_VER);
    return names;
  }

  public static Map<String, String> namesForRestore() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(MemeEmojiDdbTokens.NAME_OWNER_SUB, MemeEmojiDdbSchema.FIELD_OWNER_SUB);
    names.put(MemeEmojiDdbTokens.NAME_IS_DELETED, MemeEmojiDdbSchema.FIELD_IS_DELETED);
    names.put(MemeEmojiDdbTokens.NAME_DELETED_AT, MemeEmojiDdbSchema.FIELD_DELETED_AT);
    names.put(MemeEmojiDdbTokens.NAME_UPDATED_AT, MemeEmojiDdbSchema.FIELD_UPDATED_AT);
    names.put(MemeEmojiDdbTokens.NAME_VER, MemeEmojiDdbSchema.FIELD_VER);
    return names;
  }

  public static Map<String, String> namesForRefund() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(MemeEmojiDdbTokens.NAME_REFUND_REASON, MemeEmojiDdbSchema.FIELD_REFUND_REASON);
    names.put(MemeEmojiDdbTokens.NAME_IS_DELETED, MemeEmojiDdbSchema.FIELD_IS_DELETED);
    names.put(MemeEmojiDdbTokens.NAME_UPDATED_AT, MemeEmojiDdbSchema.FIELD_UPDATED_AT);
    names.put(MemeEmojiDdbTokens.NAME_VER, MemeEmojiDdbSchema.FIELD_VER);
    return names;
  }

  public static Map<String, String> namesForApproveReject(String... expressions) {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(MemeEmojiDdbTokens.NAME_STATUS, MemeEmojiDdbSchema.FIELD_STATUS);
    names.put(MemeEmojiDdbTokens.NAME_REVIEW_STAGE, MemeEmojiDdbSchema.FIELD_REVIEW_STAGE);
    names.put(MemeEmojiDdbTokens.NAME_FINAL_STAGE, MemeEmojiDdbSchema.FIELD_FINAL_STAGE);
    names.put(MemeEmojiDdbTokens.NAME_UPDATED_AT, MemeEmojiDdbSchema.FIELD_UPDATED_AT);
    names.put(
        MemeEmojiDdbTokens.NAME_MEME_EMOJI_IMAGE_REFS,
        MemeEmojiDdbSchema.FIELD_MEME_EMOJI_IMAGE_REFS
    );
    names.put(MemeEmojiDdbTokens.NAME_VER, MemeEmojiDdbSchema.FIELD_VER);
    names.put(MemeEmojiDdbTokens.NAME_COMMISSION_REJECT_REASON, MemeEmojiDdbSchema.FIELD_COMMISSION_REJECT_REASON);
    names.put(
        MemeEmojiDdbTokens.NAME_DRAFT_APPROVED_BY_ADMIN,
        MemeEmojiDdbSchema.FIELD_DRAFT_APPROVED_BY_ADMIN
    );
    names.put(
        MemeEmojiDdbTokens.NAME_DRAFT_APPROVED_BY_ILLUSTRATOR,
        MemeEmojiDdbSchema.FIELD_DRAFT_APPROVED_BY_ILLUSTRATOR
    );
    names.put(MemeEmojiDdbTokens.NAME_DRAFT_REJECTED, MemeEmojiDdbSchema.FIELD_DRAFT_REJECTED);
    names.put(
        MemeEmojiDdbTokens.NAME_FINAL_APPROVED_BY_ADMIN,
        MemeEmojiDdbSchema.FIELD_FINAL_APPROVED_BY_ADMIN
    );
    names.put(
        MemeEmojiDdbTokens.NAME_FINAL_APPROVED_BY_OWNER,
        MemeEmojiDdbSchema.FIELD_FINAL_APPROVED_BY_OWNER
    );
    names.put(MemeEmojiDdbTokens.NAME_FINAL_REJECTED, MemeEmojiDdbSchema.FIELD_FINAL_REJECTED);
    names.put(MemeEmojiDdbTokens.NAME_REQUEST_LIMIT, MemeEmojiDdbSchema.FIELD_REQUEST_LIMIT);
    names.put(MemeEmojiDdbTokens.NAME_NAME, MemeEmojiDdbSchema.FIELD_NAME);
    names.put(MemeEmojiDdbTokens.NAME_DESCRIPTION, MemeEmojiDdbSchema.FIELD_DESCRIPTION);
    names.put(MemeEmojiDdbTokens.NAME_PRICE, MemeEmojiDdbSchema.FIELD_PRICE);
    names.put(MemeEmojiDdbTokens.NAME_SALE_START_AT, MemeEmojiDdbSchema.FIELD_SALE_START_AT);
    names.put(MemeEmojiDdbTokens.NAME_SALE_END_AT, MemeEmojiDdbSchema.FIELD_SALE_END_AT);
    names.put(MemeEmojiDdbTokens.NAME_TAGS, MemeEmojiDdbSchema.FIELD_TAGS);
    names.entrySet().removeIf(entry -> !containsAlias(entry.getKey(), expressions));
    return names;
  }

  private static boolean containsAlias(String alias, String... expressions) {
    for (String expression : expressions) {
      if (expression != null && expression.contains(alias)) {
        return true;
      }
    }
    return false;
  }

  public static String valueOwnerSub() {
    return MemeEmojiDdbTokens.VALUE_OWNER_SUB;
  }

  public static String nameVer() {
    return MemeEmojiDdbTokens.NAME_VER;
  }

  public static String valueEmojiIllustrator() {
    return MemeEmojiDdbTokens.VALUE_EMOJI_ILLUSTRATOR;
  }

  public static String valueFromStatus() {
    return MemeEmojiDdbTokens.VALUE_FROM_STATUS;
  }

  public static String valueToStatus() {
    return MemeEmojiDdbTokens.VALUE_TO_STATUS;
  }

  public static String valueRejected() {
    return MemeEmojiDdbTokens.VALUE_REJECTED;
  }

  public static String valueCommissionRejectReason() {
    return MemeEmojiDdbTokens.VALUE_COMMISSION_REJECT_REASON;
  }

  public static String valueName() {
    return MemeEmojiDdbTokens.VALUE_NAME;
  }

  public static String valueDescription() {
    return MemeEmojiDdbTokens.VALUE_DESCRIPTION;
  }

  public static String valueDetails() {
    return MemeEmojiDdbTokens.VALUE_DETAILS;
  }

  public static String valueMemeEmojiImageRefs() {
    return MemeEmojiDdbTokens.VALUE_MEME_EMOJI_IMAGE_REFS;
  }

  public static String valuePrice() {
    return MemeEmojiDdbTokens.VALUE_PRICE;
  }

  public static String valueTags() {
    return MemeEmojiDdbTokens.VALUE_TAGS;
  }

  public static String valueSearchable() {
    return MemeEmojiDdbTokens.VALUE_SEARCHABLE;
  }

  public static String valueSaleStartAt() {
    return MemeEmojiDdbTokens.VALUE_SALE_START_AT;
  }

  public static String valueSaleEndAt() {
    return MemeEmojiDdbTokens.VALUE_SALE_END_AT;
  }

  public static String valueFee() {
    return MemeEmojiDdbTokens.VALUE_FEE;
  }

  public static String valueUpdatedAt() {
    return MemeEmojiDdbTokens.VALUE_UPDATED_AT;
  }

  public static String valueNull() {
    return MemeEmojiDdbTokens.VALUE_NULL;
  }

  public static String keyConditionReviewStage() {
    return MemeEmojiDdbTokens.NAME_REVIEW_STAGE + " = " + MemeEmojiDdbTokens.VALUE_REVIEW_STAGE;
  }

  public static String keyConditionFinalStage() {
    return MemeEmojiDdbTokens.NAME_FINAL_STAGE + " = " + MemeEmojiDdbTokens.VALUE_FINAL_STAGE;
  }

  public static String nameFinalStage() {
    return MemeEmojiDdbTokens.NAME_FINAL_STAGE;
  }

  public static String valueReviewStage() {
    return MemeEmojiDdbTokens.VALUE_REVIEW_STAGE;
  }

  public static String valueFinalStage() {
    return MemeEmojiDdbTokens.VALUE_FINAL_STAGE;
  }

  public static String valueFinalSubmit() {
    return MemeEmojiDdbTokens.VALUE_FINAL_SUBMIT;
  }

  public static String valueFinalOwnerApproved() {
    return MemeEmojiDdbTokens.VALUE_FINAL_OWNER_APPROVED;
  }

  /**
   * ReviewStageCreatedAtIndex의 partition key는 String만 허용하므로, 심사 단계를 벗어날 때는
   * NULL을 저장하지 않고 속성 자체를 제거한다.
   */
  public static String removeReviewStageFromUpdate(String updateExpression) {
    String assignment = ", " + MemeEmojiDdbTokens.NAME_REVIEW_STAGE + " = "
        + MemeEmojiDdbTokens.VALUE_REVIEW_STAGE;
    String withoutAssignment = updateExpression.replace(assignment, "");
    int addIndex = withoutAssignment.lastIndexOf(" ADD ");
    if (addIndex < 0) {
      throw new IllegalArgumentException("reviewStage removal requires an ADD clause");
    }
    return withoutAssignment.substring(0, addIndex)
        + " REMOVE " + MemeEmojiDdbTokens.NAME_REVIEW_STAGE
        + withoutAssignment.substring(addIndex);
  }

  public static String removeFinalStageFromUpdate(String updateExpression) {
    String assignment = ", " + MemeEmojiDdbTokens.NAME_FINAL_STAGE + " = "
        + MemeEmojiDdbTokens.VALUE_FINAL_STAGE;
    String withoutAssignment = updateExpression.replace(assignment, "");
    int addIndex = withoutAssignment.lastIndexOf(" ADD ");
    if (addIndex < 0) {
      throw new IllegalArgumentException("finalStage removal requires an ADD clause");
    }
    return withoutAssignment.substring(0, addIndex)
        + " REMOVE " + MemeEmojiDdbTokens.NAME_FINAL_STAGE
        + withoutAssignment.substring(addIndex);
  }

  public static String valueNullType() {
    return MemeEmojiDdbTokens.VALUE_NULL_TYPE;
  }

  public static String valueFalse() {
    return MemeEmojiDdbTokens.VALUE_FALSE;
  }

  public static String valueTrue() {
    return MemeEmojiDdbTokens.VALUE_TRUE;
  }

  public static String valueVerInc() {
    return MemeEmojiDdbTokens.VALUE_VER_INC;
  }
  public static String valueVerDec() {
    return MemeEmojiDdbTokens.VALUE_VER_DEC;
  }

  public static String nameRequestLimit() {
    return MemeEmojiDdbTokens.NAME_REQUEST_LIMIT;
  }

  public static String valueRequestLimitDec() {
    return MemeEmojiDdbTokens.VALUE_REQUEST_LIMIT_DEC;
  }

  public static String valueRequestLimitMin() {
    return MemeEmojiDdbTokens.VALUE_REQUEST_LIMIT_MIN;
  }

  public static String valueExpectedVer() {
    return MemeEmojiDdbTokens.VALUE_EXPECTED_VER;
  }

  public static String valueFinalPending() {
    return MemeEmojiDdbTokens.VALUE_FINAL_PENDING;
  }

  public static String valueIsDeleted() {
    return MemeEmojiDdbTokens.VALUE_IS_DELETED;
  }

  public static String valueStatus() {
    return MemeEmojiDdbTokens.VALUE_STATUS;
  }

  public static String valueRefundReason() {
    return MemeEmojiDdbTokens.VALUE_REFUND_REASON;
  }
  public static String statusDraftRejected() {
    return MemeEmojiDdbSchema.STATUS_DRAFT_REJECTED;
  }

  public static String valueDraftRejectedStatus() {
    return statusDraftRejected();
  }

  public static String statusFinalRejected() {
    return MemeEmojiDdbSchema.STATUS_FINAL_REJECTED;
  }

  public static String valueFinalRejectedStatus() {
    return statusFinalRejected();
  }

  public static String statusFinalPending() {
    return MemeEmojiDdbSchema.STATUS_FINAL_PENDING;
  }
}

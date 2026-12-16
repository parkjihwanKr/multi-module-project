package com.memecommerce.emoji.infra.ddb.constants;

import com.memecommerce.emoji.infra.ddb.schema.EmojiDdbSchema;
import java.util.LinkedHashMap;
import java.util.Map;

public final class EmojiDdbExpressions {

  private EmojiDdbExpressions() {}

  // 1) Put condition

  public static String conditionAttributeNotExistsId() {
    return "attribute_not_exists(" + EmojiDdbTokens.NAME_ID + ")";
  }

  // 2) Common condition

  public static String conditionExistsId() {
    return "attribute_exists(" + EmojiDdbTokens.NAME_ID + ")";
  }

  public static String conditionExistsIdAndExpectedVer() {
    return "attribute_exists("
        + EmojiDdbTokens.NAME_ID
        + ") AND "
        + EmojiDdbTokens.NAME_VER
        + " = "
        + EmojiDdbTokens.VALUE_EXPECTED_VER;
  }

  public static String conditionExistsIdAndOwnerSubAndExpectedVer() {
    return "attribute_exists("
        + EmojiDdbTokens.NAME_ID
        + ") AND "
        + EmojiDdbTokens.NAME_OWNER_SUB
        + " = "
        + EmojiDdbTokens.VALUE_OWNER_SUB
        + " AND "
        + EmojiDdbTokens.NAME_VER
        + " = "
        + EmojiDdbTokens.VALUE_EXPECTED_VER;
  }

  public static String conditionExistsIdAndOwnerSubAndExpectedVerAndNotRejected() {
    return conditionExistsIdAndOwnerSubAndExpectedVer()
        + " AND "
        + EmojiDdbTokens.NAME_STATUS
        + " <> "
        + EmojiDdbTokens.VALUE_REJECTED;
  }

  public static String conditionExistsIdAndOwnerSubAndExpectedVerAndNotDeletedAndNotRejected() {
    return conditionExistsIdAndOwnerSubAndExpectedVerAndNotRejected()
        + " AND "
        + EmojiDdbTokens.NAME_IS_DELETED
        + " = "
        + EmojiDdbTokens.VALUE_FALSE
        + " AND attribute_not_exists("
        + EmojiDdbTokens.NAME_DELETED_AT
        + ")";
  }

  public static String conditionExistsIdAndOwnerSubAndExpectedVerAndDeletedAndNotRejected() {
    return conditionExistsIdAndOwnerSubAndExpectedVerAndNotRejected()
        + " AND ("
        + EmojiDdbTokens.NAME_IS_DELETED
        + " = "
        + EmojiDdbTokens.VALUE_TRUE
        + " OR attribute_exists("
        + EmojiDdbTokens.NAME_DELETED_AT
        + "))";
  }

  public static String conditionExistsIdAndVerAndNotRejected() {
    return "attribute_exists("
        + EmojiDdbTokens.NAME_ID
        + ") AND "
        + EmojiDdbTokens.NAME_VER
        + " = "
        + EmojiDdbTokens.VALUE_EXPECTED_VER
        + " AND "
        + EmojiDdbTokens.NAME_STATUS
        + " <> "
        + EmojiDdbTokens.VALUE_REJECTED;
  }

  public static String conditionExistsIdAndStatusPending() {
    return "attribute_exists("
        + EmojiDdbTokens.NAME_ID
        + ") AND "
        + EmojiDdbTokens.NAME_STATUS
        + " = "
        + EmojiDdbTokens.VALUE_PENDING;
  }

  public static String conditionExistsIdAndStatusPendingAndExpectedVer() {
    return conditionExistsIdAndStatusPending()
        + " AND "
        + EmojiDdbTokens.NAME_VER
        + " = "
        + EmojiDdbTokens.VALUE_EXPECTED_VER;
  }

  public static String conditionExistsIdAndNotDeleted() {
    return "attribute_exists("
        + EmojiDdbTokens.NAME_ID
        + ") AND "
        + EmojiDdbTokens.NAME_IS_DELETED
        + " = "
        + EmojiDdbTokens.VALUE_FALSE
        + " AND attribute_not_exists("
        + EmojiDdbTokens.NAME_DELETED_AT
        + ")";
  }

  public static String conditionRefundEmoji() {
    return "attribute_exists("
        + EmojiDdbTokens.NAME_ID
        + ") AND "
        + EmojiDdbTokens.NAME_VER
        + " = "
        + EmojiDdbTokens.VALUE_EXPECTED_VER
        + " AND "
        + EmojiDdbTokens.NAME_IS_DELETED
        + " = "
        + EmojiDdbTokens.VALUE_FALSE
        + " AND attribute_not_exists("
        + EmojiDdbTokens.NAME_REFUND_REASON
        + ")";
  }

  public static String conditionExistsIdAndDeletedAndNotRejected() {
    return "attribute_exists("
        + EmojiDdbTokens.NAME_ID
        + ") AND ("
        + EmojiDdbTokens.NAME_IS_DELETED
        + " = "
        + EmojiDdbTokens.VALUE_TRUE
        + " OR attribute_exists("
        + EmojiDdbTokens.NAME_DELETED_AT
        + ")) AND "
        + EmojiDdbTokens.NAME_STATUS
        + " <> "
        + EmojiDdbTokens.VALUE_REJECTED;
  }

  // 3) Update expression

  public static String updatePatchEmoji() {
    return "SET "
        + EmojiDdbTokens.NAME_STATUS + " = " + EmojiDdbTokens.VALUE_PENDING
        + ", " + EmojiDdbTokens.NAME_NAME + " = " + EmojiDdbTokens.VALUE_NAME
        + ", " + EmojiDdbTokens.NAME_DESCRIPTION + " = " + EmojiDdbTokens.VALUE_DESCRIPTION
        + ", " + EmojiDdbTokens.NAME_PRIMARY_IMAGE_KEY + " = "
        + EmojiDdbTokens.VALUE_PRIMARY_IMAGE_KEY
        + ", " + EmojiDdbTokens.NAME_EMOJI_IMAGE_REFS + " = "
        + EmojiDdbTokens.VALUE_EMOJI_IMAGE_REFS
        + ", " + EmojiDdbTokens.NAME_UPDATED_AT + " = " + EmojiDdbTokens.VALUE_UPDATED_AT
        + " ADD " + EmojiDdbTokens.NAME_VER + " " + EmojiDdbTokens.VALUE_ONE;
  }

  public static String updatePatchTxnEmojiPack() {
    return "SET "
        + EmojiDdbTokens.NAME_NAME + " = " + EmojiDdbTokens.VALUE_NAME
        + ", " + EmojiDdbTokens.NAME_DESCRIPTION + " = " + EmojiDdbTokens.VALUE_DESCRIPTION
        + ", " + EmojiDdbTokens.NAME_IS_DERIVATIVE + " = " + EmojiDdbTokens.VALUE_IS_DERIVATIVE
        + ", " + EmojiDdbTokens.NAME_EMOJI_IMAGE_REFS + " = "
        + EmojiDdbTokens.VALUE_EMOJI_IMAGE_REFS
        + ", " + EmojiDdbTokens.NAME_TAGS + " = " + EmojiDdbTokens.VALUE_TAGS
        + ", " + EmojiDdbTokens.NAME_PRICE + " = " + EmojiDdbTokens.VALUE_PRICE
        + ", " + EmojiDdbTokens.NAME_SALE_START_AT + " = " + EmojiDdbTokens.VALUE_SALE_START_AT
        + ", " + EmojiDdbTokens.NAME_SALE_END_AT + " = " + EmojiDdbTokens.VALUE_SALE_END_AT
        + ", " + EmojiDdbTokens.NAME_SEARCHABLE + " = " + EmojiDdbTokens.VALUE_SEARCHABLE
        + ", " + EmojiDdbTokens.NAME_SEARCH_BOOST_SCORE + " = "
        + EmojiDdbTokens.VALUE_SEARCH_BOOST_SCORE
        + ", " + EmojiDdbTokens.NAME_STATUS + " = " + EmojiDdbTokens.VALUE_STATUS
        + ", " + EmojiDdbTokens.NAME_UPDATED_AT + " = " + EmojiDdbTokens.VALUE_UPDATED_AT
        + ", " + EmojiDdbTokens.NAME_VER + " = " + EmojiDdbTokens.VALUE_NEXT_VER;
  }

  public static String updateApproveEmoji() {
    return "SET "
        + EmojiDdbTokens.NAME_PREVIOUS_STATUS + " = " + EmojiDdbTokens.VALUE_PREVIOUS_STATUS
        + ", " + EmojiDdbTokens.NAME_STATUS + " = " + EmojiDdbTokens.VALUE_STATUS
        + ", " + EmojiDdbTokens.NAME_COMMISSION_REJECT_REASON + " = "
        + EmojiDdbTokens.VALUE_COMMISSION_REJECT_REASON
        + ", " + EmojiDdbTokens.NAME_EMOJI_IMAGE_REFS + " = "
        + EmojiDdbTokens.VALUE_EMOJI_IMAGE_REFS
        + ", " + EmojiDdbTokens.NAME_UPDATED_AT + " = " + EmojiDdbTokens.VALUE_UPDATED_AT
        + " ADD " + EmojiDdbTokens.NAME_VER + " " + EmojiDdbTokens.VALUE_ONE;
  }

  public static String updateReplacePrimaryEmojiImage() {
    return "SET "
        + EmojiDdbTokens.NAME_PRIMARY_IMAGE_KEY + " = "
        + EmojiDdbTokens.VALUE_PRIMARY_IMAGE_KEY
        + ", " + EmojiDdbTokens.NAME_EMOJI_IMAGE_REFS + " = "
        + EmojiDdbTokens.VALUE_EMOJI_IMAGE_REFS
        + ", " + EmojiDdbTokens.NAME_UPDATED_AT + " = " + EmojiDdbTokens.VALUE_UPDATED_AT
        + " ADD " + EmojiDdbTokens.NAME_VER + " " + EmojiDdbTokens.VALUE_ONE;
  }

  public static String updateSoftDeleteEmoji() {
    return "SET "
        + EmojiDdbTokens.NAME_UPDATED_AT + " = " + EmojiDdbTokens.VALUE_UPDATED_AT
        + ", " + EmojiDdbTokens.NAME_IS_DELETED + " = " + EmojiDdbTokens.VALUE_TRUE
        + ", " + EmojiDdbTokens.NAME_DELETED_AT + " = " + EmojiDdbTokens.VALUE_DELETE_AT
        + ", " + EmojiDdbTokens.NAME_PREVIOUS_STATUS + " = " + EmojiDdbTokens.NAME_STATUS
        + ", " + EmojiDdbTokens.NAME_STATUS + " = " + EmojiDdbTokens.VALUE_STATUS
        + " ADD " + EmojiDdbTokens.NAME_VER + " " + EmojiDdbTokens.VALUE_ONE;
  }

  public static String updateRestoreEmoji() {
    return "SET "
        + EmojiDdbTokens.NAME_IS_DELETED + " = " + EmojiDdbTokens.VALUE_FALSE
        + ", " + EmojiDdbTokens.NAME_UPDATED_AT + " = " + EmojiDdbTokens.VALUE_UPDATED_AT
        + ", " + EmojiDdbTokens.NAME_STATUS + " = if_not_exists("
        + EmojiDdbTokens.NAME_PREVIOUS_STATUS + ", " + EmojiDdbTokens.VALUE_STATUS + ")"
        + " REMOVE " + EmojiDdbTokens.NAME_DELETED_AT + ", " + EmojiDdbTokens.NAME_PREVIOUS_STATUS
        + " ADD " + EmojiDdbTokens.NAME_VER + " " + EmojiDdbTokens.VALUE_ONE;
  }

  public static String updateRefundEmoji() {
    return "SET "
        + EmojiDdbTokens.NAME_REFUND_REASON + " = "
        + EmojiDdbTokens.VALUE_REFUND_REASON
        + ", " + EmojiDdbTokens.NAME_UPDATED_AT + " = "
        + EmojiDdbTokens.VALUE_UPDATED_AT
        + " ADD " + EmojiDdbTokens.NAME_VER + " " + EmojiDdbTokens.VALUE_ONE;
  }

  // 4) Projection expression

  public static String projectionSummary() {
    return EmojiDdbTokens.NAME_ID
        + ", " + EmojiDdbTokens.NAME_NAME
        + ", " + EmojiDdbTokens.NAME_DESCRIPTION
        + ", " + EmojiDdbTokens.NAME_OWNER_SUB
        + ", " + EmojiDdbTokens.NAME_STATUS
        + ", " + EmojiDdbTokens.NAME_PRIMARY_IMAGE_KEY
        + ", " + EmojiDdbTokens.NAME_CREATED_AT;
  }

  // 5) Expression attribute names

  public static Map<String, String> namesForCreateEmojiPut() {
    return Map.of(
        EmojiDdbTokens.NAME_ID,
        EmojiDdbSchema.FIELD_ID);
  }

  public static Map<String, String> namesForApproveEmoji() {
    return Map.of(
        EmojiDdbTokens.NAME_COMMISSION_REJECT_REASON, EmojiDdbSchema.FIELD_COMMISSION_REJECT_REASON,
        EmojiDdbTokens.NAME_ID, EmojiDdbSchema.FIELD_ID,
        EmojiDdbTokens.NAME_PREVIOUS_STATUS, EmojiDdbSchema.FIELD_PREVIOUS_STATUS,
        EmojiDdbTokens.NAME_STATUS, EmojiDdbSchema.FIELD_STATUS,
        EmojiDdbTokens.NAME_EMOJI_IMAGE_REFS, EmojiDdbSchema.FIELD_EMOJI_IMAGE_REFS,
        EmojiDdbTokens.NAME_UPDATED_AT, EmojiDdbSchema.FIELD_UPDATED_AT,
        EmojiDdbTokens.NAME_VER, EmojiDdbSchema.FIELD_VER);
  }

  public static Map<String, String> namesForEmojiFields() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(EmojiDdbTokens.NAME_ID, EmojiDdbSchema.FIELD_ID);
    names.put(EmojiDdbTokens.NAME_OWNER_SUB, EmojiDdbSchema.FIELD_OWNER_SUB);
    names.put(EmojiDdbTokens.NAME_NAME, EmojiDdbSchema.FIELD_NAME);
    names.put(EmojiDdbTokens.NAME_DESCRIPTION, EmojiDdbSchema.FIELD_DESCRIPTION);
    names.put(EmojiDdbTokens.NAME_STATUS, EmojiDdbSchema.FIELD_STATUS);
    names.put(EmojiDdbTokens.NAME_PREVIOUS_STATUS, EmojiDdbSchema.FIELD_PREVIOUS_STATUS);
    names.put(EmojiDdbTokens.NAME_TAGS, EmojiDdbSchema.FIELD_TAGS);
    names.put(EmojiDdbTokens.NAME_PRICE, EmojiDdbSchema.FIELD_PRICE);
    names.put(EmojiDdbTokens.NAME_CREATED_AT, EmojiDdbSchema.FIELD_CREATED_AT);
    names.put(EmojiDdbTokens.NAME_UPDATED_AT, EmojiDdbSchema.FIELD_UPDATED_AT);
    names.put(EmojiDdbTokens.NAME_SALE_START_AT, EmojiDdbSchema.FIELD_SALE_START_AT);
    names.put(EmojiDdbTokens.NAME_SALE_END_AT, EmojiDdbSchema.FIELD_SALE_END_AT);
    names.put(EmojiDdbTokens.NAME_IS_DELETED, EmojiDdbSchema.FIELD_IS_DELETED);
    names.put(EmojiDdbTokens.NAME_DELETED_AT, EmojiDdbSchema.FIELD_DELETED_AT);
    names.put(EmojiDdbTokens.NAME_VER, EmojiDdbSchema.FIELD_VER);
    names.put(EmojiDdbTokens.NAME_PRIMARY_IMAGE_KEY, EmojiDdbSchema.FIELD_PRIMARY_IMAGE_KEY);
    names.put(EmojiDdbTokens.NAME_EMOJI_IMAGE_REFS, EmojiDdbSchema.FIELD_EMOJI_IMAGE_REFS);
    names.put(EmojiDdbTokens.NAME_IS_DERIVATIVE, EmojiDdbSchema.FIELD_IS_DERIVATIVE);
    names.put(EmojiDdbTokens.NAME_SEARCHABLE, EmojiDdbSchema.FIELD_SEARCHABLE);
    names.put(EmojiDdbTokens.NAME_SEARCH_BOOST_SCORE, EmojiDdbSchema.FIELD_SEARCH_BOOST_SCORE);
    names.put(EmojiDdbTokens.NAME_REJECT_REASON, EmojiDdbSchema.FIELD_REJECT_REASON);
    names.put(EmojiDdbTokens.NAME_REFUND_REASON, EmojiDdbSchema.FIELD_REFUND_REASON);
    return names;
  }

  public static Map<String, String> namesForPatchTxnEmojiPack() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(EmojiDdbTokens.NAME_ID, EmojiDdbSchema.FIELD_ID);
    names.put(EmojiDdbTokens.NAME_OWNER_SUB, EmojiDdbSchema.FIELD_OWNER_SUB);
    names.put(EmojiDdbTokens.NAME_NAME, EmojiDdbSchema.FIELD_NAME);
    names.put(EmojiDdbTokens.NAME_DESCRIPTION, EmojiDdbSchema.FIELD_DESCRIPTION);
    names.put(EmojiDdbTokens.NAME_IS_DERIVATIVE, EmojiDdbSchema.FIELD_IS_DERIVATIVE);
    names.put(EmojiDdbTokens.NAME_EMOJI_IMAGE_REFS, EmojiDdbSchema.FIELD_EMOJI_IMAGE_REFS);
    names.put(EmojiDdbTokens.NAME_TAGS, EmojiDdbSchema.FIELD_TAGS);
    names.put(EmojiDdbTokens.NAME_PRICE, EmojiDdbSchema.FIELD_PRICE);
    names.put(EmojiDdbTokens.NAME_SALE_START_AT, EmojiDdbSchema.FIELD_SALE_START_AT);
    names.put(EmojiDdbTokens.NAME_SALE_END_AT, EmojiDdbSchema.FIELD_SALE_END_AT);
    names.put(EmojiDdbTokens.NAME_SEARCHABLE, EmojiDdbSchema.FIELD_SEARCHABLE);
    names.put(EmojiDdbTokens.NAME_SEARCH_BOOST_SCORE, EmojiDdbSchema.FIELD_SEARCH_BOOST_SCORE);
    names.put(EmojiDdbTokens.NAME_STATUS, EmojiDdbSchema.FIELD_STATUS);
    names.put(EmojiDdbTokens.NAME_UPDATED_AT, EmojiDdbSchema.FIELD_UPDATED_AT);
    names.put(EmojiDdbTokens.NAME_VER, EmojiDdbSchema.FIELD_VER);
    return names;
  }

  public static Map<String, String> namesForSummaryProjection() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(EmojiDdbTokens.NAME_ID, EmojiDdbSchema.FIELD_ID);
    names.put(EmojiDdbTokens.NAME_NAME, EmojiDdbSchema.FIELD_NAME);
    names.put(EmojiDdbTokens.NAME_DESCRIPTION, EmojiDdbSchema.FIELD_DESCRIPTION);
    names.put(EmojiDdbTokens.NAME_OWNER_SUB, EmojiDdbSchema.FIELD_OWNER_SUB);
    names.put(EmojiDdbTokens.NAME_STATUS, EmojiDdbSchema.FIELD_STATUS);
    names.put(EmojiDdbTokens.NAME_PRIMARY_IMAGE_KEY, EmojiDdbSchema.FIELD_PRIMARY_IMAGE_KEY);
    names.put(EmojiDdbTokens.NAME_CREATED_AT, EmojiDdbSchema.FIELD_CREATED_AT);
    return names;
  }

  // 6) Token getter

  public static String valueOwnerSub() {
    return EmojiDdbTokens.VALUE_OWNER_SUB;
  }

  public static String valueName() {
    return EmojiDdbTokens.VALUE_NAME;
  }

  public static String valueDescription() {
    return EmojiDdbTokens.VALUE_DESCRIPTION;
  }

  public static String valueStatus() {
    return EmojiDdbTokens.VALUE_STATUS;
  }

  public static String valuePreviousStatus() {
    return EmojiDdbTokens.VALUE_PREVIOUS_STATUS;
  }

  public static String valueTags() {
    return EmojiDdbTokens.VALUE_TAGS;
  }

  public static String valuePrice() {
    return EmojiDdbTokens.VALUE_PRICE;
  }

  public static String valueSaleStartAt() {
    return EmojiDdbTokens.VALUE_SALE_START_AT;
  }

  public static String valueSaleEndAt() {
    return EmojiDdbTokens.VALUE_SALE_END_AT;
  }

  public static String valueIsDerivative() {
    return EmojiDdbTokens.VALUE_IS_DERIVATIVE;
  }

  public static String valueSearchable() {
    return EmojiDdbTokens.VALUE_SEARCHABLE;
  }

  public static String valueSearchBoostScore() {
    return EmojiDdbTokens.VALUE_SEARCH_BOOST_SCORE;
  }

  public static String valuePrimaryImageKey() {
    return EmojiDdbTokens.VALUE_PRIMARY_IMAGE_KEY;
  }

  public static String valueEmojiImageRefs() {
    return EmojiDdbTokens.VALUE_EMOJI_IMAGE_REFS;
  }

  public static String valueUpdatedAt() {
    return EmojiDdbTokens.VALUE_UPDATED_AT;
  }

  public static String valueExpectedVer() {
    return EmojiDdbTokens.VALUE_EXPECTED_VER;
  }

  public static String valueNextVer() {
    return EmojiDdbTokens.VALUE_NEXT_VER;
  }

  public static String valueOne() {
    return EmojiDdbTokens.VALUE_ONE;
  }

  public static String valueZero() {
    return EmojiDdbTokens.VALUE_ZERO;
  }

  public static String valueTrue() {
    return EmojiDdbTokens.VALUE_TRUE;
  }

  public static String valueFalse() {
    return EmojiDdbTokens.VALUE_FALSE;
  }

  public static String valueDeleteAt() {
    return EmojiDdbTokens.VALUE_DELETE_AT;
  }

  public static String valuePending() {
    return EmojiDdbTokens.VALUE_PENDING;
  }

  public static String valueRejected() {
    return EmojiDdbTokens.VALUE_REJECTED;
  }

  public static String valueRefundReason() {
    return EmojiDdbTokens.VALUE_REFUND_REASON;
  }
}

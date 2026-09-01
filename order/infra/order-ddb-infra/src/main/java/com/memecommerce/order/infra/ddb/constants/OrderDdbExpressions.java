package com.memecommerce.order.infra.ddb.constants;

import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import java.util.LinkedHashMap;
import java.util.Map;

public final class OrderDdbExpressions {

  private OrderDdbExpressions() {
  }

  public static final String CONDITION_ATTRIBUTE_NOT_EXISTS_PK =
      conditionAttributeNotExistsPk();
  public static final String CONDITION_ATTRIBUTE_NOT_EXISTS_ID_NAME =
      conditionAttributeNotExistsIdName();
  public static final String CONDITION_ATTRIBUTE_NOT_EXISTS_ID_FIELD =
      conditionAttributeNotExistsIdField();
  public static final String CONDITION_ATTRIBUTE_EXISTS_ID_NAME =
      conditionAttributeExistsIdName();
  public static final String CONDITION_UPDATE_ON_CREATE_ALLOWED =
      conditionUpdateOnCreateAllowed();
  public static final String CONDITION_MARK_PAID_ALLOWED = conditionMarkPaidAllowed();
  public static final String CONDITION_STATUS_PREPARE_OR_CANCELLED =
      conditionStatusPrepareOrCancelled();
  public static final String CONDITION_MARK_DELETED_ALLOWED = conditionMarkDeletedAllowed();
  public static final String CONDITION_MARK_PAID_IF_AWAITING_PAYMENT =
      conditionMarkPaidIfAwaitingPayment();
  public static final String CONDITION_FILTER_NOT_DELETED = conditionFilterNotDeleted();
  public static final String CONDITION_FILTER_STATUS_AND_NOT_DELETED =
      conditionFilterStatusAndNotDeleted();
  public static final String KEY_CONDITION_ORDERED_SUB_TARGET_ID =
      keyConditionOrderedSubTargetId();
  public static final String KEY_CONDITION_IDEMPOTENCY_KEY = keyConditionIdempotencyKey();
  public static final String KEY_CONDITION_ORDERED_SUB = keyConditionOrderedSub();
  public static final String KEY_CONDITION_ITEM_OWNER_SUB = keyConditionItemOwnerSub();
  public static final String CONDITION_PREPARE_REUSE_ALLOWED = conditionPrepareReuseAllowed();
  public static final String CONDITION_PATCH_ALLOWED = conditionPatchAllowed();
  public static final String CONDITION_PREPARE_OVERWRITE_ALLOWED =
      conditionPrepareOverwriteAllowed();
  public static final String CONDITION_CANCEL_ALLOWED = conditionCancelAllowed();
  public static final String CONDITION_OUTBOX_PENDING = conditionOutboxPending();
  public static final String CONDITION_OUTBOX_DONE_ALLOWED = conditionOutboxDoneAllowed();
  public static final String CONDITION_OUTBOX_DONE_FROM_PROCESSING_OR_PENDING =
      conditionOutboxDoneFromProcessingOrPending();
  public static final String CONDITION_OUTBOX_RETRY_PROCESSING_ALLOWED =
      conditionOutboxRetryProcessingAllowed();
  public static final String CONDITION_REFUND_SYNC_ORDER_ALLOWED =
      conditionRefundSyncOrderAllowed();
  public static final String CONDITION_REFUND_MARK_DONE_ORDER_ALLOWED =
      conditionRefundMarkDoneOrderAllowed();
  public static final String CONDITION_SOFT_DELETE_ALLOWED = conditionSoftDeleteAllowed();
  public static final String CONDITION_RESTORE_ALLOWED = conditionRestoreAllowed();
  public static final String CONDITION_VERSION_MATCH = conditionVersionMatch();
  public static final String CONDITION_VERSION_MATCH_IF_PRESENT =
      conditionVersionMatchIfPresent();
  public static final String UPDATE_SET_STATUS = updateSetStatus();
  public static final String UPDATE_SET_PREFIX = updateSetPrefix();
  public static final String UPDATE_VER_INCREMENT = updateVerIncrement();
  public static final String UPDATE_SET_MARK_PAID_IF_AWAITING_PAYMENT =
      updateSetMarkPaidIfAwaitingPayment();
  public static final String UPDATE_SET_PREPARE_REUSE = updateSetPrepareReuse();
  public static final String UPDATE_SET_PATCH_PAYMENT = updateSetPatchPayment();
  public static final String UPDATE_SET_PREPARE_OVERWRITE_CANCEL =
      updateSetPrepareOverwriteCancel();
  public static final String UPDATE_SET_CANCEL = updateSetCancel();
  public static final String UPDATE_SET_OUTBOX_PUBLISHED = updateSetOutboxPublished();
  public static final String UPDATE_SET_OUTBOX_PROCESSING = updateSetOutboxProcessing();
  public static final String UPDATE_SET_OUTBOX_DONE = updateSetOutboxDone();
  public static final String UPDATE_SET_OUTBOX_FAILED = updateSetOutboxFailed();
  public static final String UPDATE_SET_REFUND_DONE = updateSetRefundDone();
  public static final String UPDATE_SET_REFUND_SYNC = updateSetRefundSync();
  public static final String UPDATE_SET_SOFT_DELETE_FIELDS = updateSetSoftDeleteFields();
  public static final String UPDATE_RESTORE_FIELDS = updateRestoreFields();
  public static final String PROJECTION_STATUS_SUB_IDEMPOTENCY_KEY =
      projectionStatusSubIdempotencyKey();
  public static final String PROJECTION_STATUS_IDEMPOTENCY_KEY =
      projectionStatusIdempotencyKey();
  public static final String PROJECTION_STATUS = projectionStatus();

  public static String conditionAttributeNotExistsPk() {
    return "attribute_not_exists(" + OrderDdbTokens.NAME_PK + ")";
  }

  public static String conditionAttributeNotExistsIdName() {
    return "attribute_not_exists(" + OrderDdbTokens.NAME_ID + ")";
  }

  public static String conditionAttributeNotExistsIdField() {
    return "attribute_not_exists(" + OrderDdbSchema.FIELD_ID + ")";
  }

  public static String conditionAttributeExistsIdName() {
    return "attribute_exists(" + OrderDdbTokens.NAME_ID + ")";
  }

  public static String conditionAttributeExistsIdField() {
    return "attribute_exists(" + OrderDdbSchema.FIELD_ID + ")";
  }

  public static String conditionUpdateOnCreateAllowed() {
    return conditionAttributeExistsIdName()
        + " AND " + OrderDdbTokens.NAME_STATUS + " = " + OrderDdbTokens.VALUE_PREPARE;
  }

  public static String conditionMarkPaidAllowed() {
    return conditionAttributeExistsIdName()
        + " AND (" + OrderDdbTokens.NAME_STATUS + " = " + OrderDdbTokens.VALUE_PREPARE
        + " OR " + OrderDdbTokens.NAME_STATUS + " = " + OrderDdbTokens.VALUE_CANCELLED + ")";
  }

  public static String conditionStatusPrepareOrCancelled() {
    return OrderDdbTokens.NAME_STATUS
        + " IN (" + OrderDdbTokens.VALUE_PREPARE
        + ", " + OrderDdbTokens.VALUE_CANCELLED + ")";
  }

  public static String conditionMarkDeletedAllowed() {
    return OrderDdbTokens.NAME_STATUS
        + " IN (" + OrderDdbTokens.VALUE_CONFIRMED
        + ", " + OrderDdbTokens.VALUE_CANCELLED
        + ", " + OrderDdbTokens.VALUE_REFUNDED
        + ", " + OrderDdbTokens.VALUE_REJECTED + ")";
  }

  public static String conditionMarkPaidIfAwaitingPayment() {
    return conditionAttributeExistsIdField()
        + " AND (" + OrderDdbTokens.NAME_STATUS + " = " + OrderDdbTokens.VALUE_PREPARE
        + " OR " + OrderDdbTokens.NAME_STATUS + " = "
        + OrderDdbTokens.VALUE_PAYMENT_PENDING + ")";
  }

  public static String conditionFilterNotDeleted() {
    return "attribute_not_exists(" + OrderDdbTokens.NAME_IS_DELETED + ") OR "
        + OrderDdbTokens.NAME_IS_DELETED + " = " + OrderDdbTokens.VALUE_FALSE;
  }

  public static String conditionFilterStatusAndNotDeleted() {
    return OrderDdbTokens.NAME_STATUS
        + " = " + OrderDdbTokens.VALUE_STATUS
        + " AND (" + conditionFilterNotDeleted() + ")";
  }

  public static String keyConditionOrderedSubTargetId() {
    return OrderDdbSchema.FIELD_ORDERED_SUB
        + " = " + OrderDdbTokens.VALUE_ORDERED_SUB
        + " AND " + OrderDdbSchema.FIELD_TARGET_ID
        + " = " + OrderDdbTokens.VALUE_TARGET_ID;
  }

  public static String keyConditionIdempotencyKey() {
    return OrderDdbSchema.FIELD_IDEMPOTENCY_KEY
        + " = " + OrderDdbTokens.VALUE_IDEMPOTENCY_KEY;
  }

  public static String keyConditionOrderedSub() {
    return OrderDdbSchema.FIELD_ORDERED_SUB
        + " = " + OrderDdbTokens.VALUE_ORDERED_SUB;
  }

  public static String keyConditionItemOwnerSub() {
    return OrderDdbSchema.FIELD_ITEM_OWNER_SUB
        + " = " + OrderDdbTokens.VALUE_ITEM_OWNER_SUB;
  }

  public static String conditionPrepareReuseAllowed() {
    return conditionAttributeExistsIdName()
        + " AND " + OrderDdbTokens.NAME_ST + "=" + OrderDdbTokens.VALUE_PAYMENT_PENDING
        + " AND " + OrderDdbTokens.NAME_IDEMPOTENCY_KEY + "="
        + OrderDdbTokens.VALUE_IDEMPOTENCY_KEY;
  }

  public static String conditionPatchAllowed() {
    return conditionAttributeExistsIdName()
        + " AND " + OrderDdbTokens.NAME_ORDERED_SUB + "=" + OrderDdbTokens.VALUE_SUB
        + " AND " + OrderDdbTokens.NAME_IDEMPOTENCY_KEY + "="
        + OrderDdbTokens.VALUE_IDEMPOTENCY_KEY
        + " AND " + OrderDdbTokens.NAME_TARGET_ID + "=" + OrderDdbTokens.VALUE_TARGET_ID
        + " AND (" + OrderDdbTokens.NAME_ST + "=" + OrderDdbTokens.VALUE_PAYMENT_PENDING
        + " OR " + OrderDdbTokens.NAME_ST + "=" + OrderDdbTokens.VALUE_PREPARE + ")";
  }

  public static String conditionPrepareOverwriteAllowed() {
    return conditionAttributeExistsIdName()
        + " AND " + OrderDdbTokens.NAME_ST + " = " + OrderDdbTokens.VALUE_PAYMENT_PENDING;
  }

  public static String conditionCancelAllowed() {
    return conditionAttributeExistsIdName()
        + " AND " + OrderDdbTokens.NAME_ORDERED_SUB + " = " + OrderDdbTokens.VALUE_SUB
        + " AND ("
        + "(" + OrderDdbTokens.NAME_ST + " = " + OrderDdbTokens.VALUE_PAYMENT_PENDING
        + " AND " + OrderDdbTokens.NAME_IDEMPOTENCY_KEY + " = "
        + OrderDdbTokens.VALUE_IDEMPOTENCY_KEY + ") OR "
        + "(" + OrderDdbTokens.NAME_ST + " = " + OrderDdbTokens.VALUE_CANCELLED
        + " AND " + OrderDdbTokens.NAME_IDEMPOTENCY_KEY + " = "
        + OrderDdbTokens.VALUE_IDEMPOTENCY_KEY + ")"
        + ")";
  }

  public static String conditionOutboxPending() {
    return conditionAttributeExistsIdName()
        + " AND " + OrderDdbTokens.NAME_ST + "=" + OrderDdbTokens.VALUE_PENDING;
  }

  public static String conditionOutboxDoneAllowed() {
    return conditionAttributeExistsIdName()
        + " AND (" + OrderDdbTokens.NAME_ST + "=" + OrderDdbTokens.VALUE_PROCESSING
        + " OR " + OrderDdbTokens.NAME_ST + "=" + OrderDdbTokens.VALUE_PENDING
        + " OR " + OrderDdbTokens.NAME_ST + "=" + OrderDdbTokens.VALUE_PUBLISHED + ")";
  }

  public static String conditionOutboxDoneFromProcessingOrPending() {
    return conditionAttributeExistsIdName()
        + " AND (" + OrderDdbTokens.NAME_ST + "=" + OrderDdbTokens.VALUE_PROCESSING
        + " OR " + OrderDdbTokens.NAME_ST + "=" + OrderDdbTokens.VALUE_PENDING + ")";
  }

  public static String conditionOutboxRetryProcessingAllowed() {
    return conditionAttributeExistsIdName()
        + " AND (" + OrderDdbTokens.NAME_ST + "=" + OrderDdbTokens.VALUE_PUBLISHED
        + " OR " + OrderDdbTokens.NAME_ST + "=" + OrderDdbTokens.VALUE_PENDING
        + " OR " + OrderDdbTokens.NAME_ST + "=" + OrderDdbTokens.VALUE_FAILED + ")";
  }

  public static String conditionRefundSyncOrderAllowed() {
    return conditionAttributeExistsIdName()
        + " AND (" + OrderDdbTokens.NAME_STATUS + " = " + OrderDdbTokens.VALUE_SHIPPING
        + " OR " + OrderDdbTokens.NAME_STATUS + " = " + OrderDdbTokens.VALUE_PAID
        + " OR " + OrderDdbTokens.NAME_STATUS + " = " + OrderDdbTokens.VALUE_COMPLETED + ")";
  }

  public static String conditionRefundMarkDoneOrderAllowed() {
    return conditionAttributeExistsIdName()
        + " AND (" + OrderDdbTokens.NAME_ST + "=" + OrderDdbTokens.VALUE_REFUNDING + ")"
        + " AND (" + OrderDdbTokens.NAME_IDEMPOTENCY_KEY + " = "
        + OrderDdbTokens.VALUE_IDEMPOTENCY_KEY + ")";
  }

  public static String conditionSoftDeleteAllowed() {
    return "attribute_exists(" + OrderDdbSchema.FIELD_ID + ")"
        + " AND (attribute_not_exists(" + OrderDdbTokens.NAME_IS_DELETED + ") OR "
        + OrderDdbTokens.NAME_IS_DELETED + " = " + OrderDdbTokens.VALUE_EXPECTED_FLAG + ")";
  }

  public static String conditionRestoreAllowed() {
    return "attribute_exists(" + OrderDdbSchema.FIELD_ID + ")"
        + " AND " + OrderDdbTokens.NAME_IS_DELETED + " = "
        + OrderDdbTokens.VALUE_EXPECTED_FLAG;
  }

  public static String conditionVersionMatch() {
    return OrderDdbTokens.NAME_VER + " = " + OrderDdbTokens.VALUE_EXPECTED_VER;
  }

  public static String conditionVersionMatchIfPresent() {
    return "(attribute_not_exists(" + OrderDdbTokens.NAME_VER + ") OR "
        + OrderDdbTokens.NAME_VER + " = " + OrderDdbTokens.VALUE_EXPECTED_VER + ")";
  }

  public static String updateSetStatus() {
    return "SET " + OrderDdbTokens.NAME_STATUS + " = " + OrderDdbTokens.VALUE_STATUS;
  }

  public static String updateSetPrefix() {
    return "SET ";
  }

  public static String updateVerIncrement() {
    return OrderDdbTokens.NAME_VER
        + " = if_not_exists(" + OrderDdbTokens.NAME_VER
        + ", " + OrderDdbTokens.VALUE_INITIAL_VER + ") + "
        + OrderDdbTokens.VALUE_VER_INCREMENT;
  }

  public static String updateSetMarkPaidIfAwaitingPayment() {
    return "SET " + OrderDdbTokens.NAME_STATUS + " = " + OrderDdbTokens.VALUE_PAID
        + ", " + OrderDdbTokens.NAME_PAID_AT + " = " + OrderDdbTokens.VALUE_PAID_AT
        + ", " + OrderDdbTokens.NAME_UPDATED_AT + " = " + OrderDdbTokens.VALUE_UPDATED_AT
        + " ADD " + OrderDdbTokens.NAME_VER + " " + OrderDdbTokens.VALUE_VER_INCREMENT;
  }

  public static String updateSetPrepareReuse() {
    return "SET " + OrderDdbTokens.NAME_QUANTITY + "=" + OrderDdbTokens.VALUE_QUANTITY
        + ", " + OrderDdbTokens.NAME_PRICE + "=" + OrderDdbTokens.VALUE_PRICE
        + ", " + OrderDdbTokens.NAME_TOTAL_PRICE + "=" + OrderDdbTokens.VALUE_TOTAL_PRICE
        + ", " + OrderDdbTokens.NAME_ITEM_OWNER_SUB + "="
        + OrderDdbTokens.VALUE_ITEM_OWNER_SUB
        + ", " + OrderDdbTokens.NAME_ITEM_OWNER_NICKNAME + "="
        + OrderDdbTokens.VALUE_ITEM_OWNER_NICKNAME
        + ", " + OrderDdbTokens.NAME_ITEM_COVER_IMAGE_KEY + "="
        + OrderDdbTokens.VALUE_ITEM_COVER_IMAGE_KEY
        + ", " + OrderDdbTokens.NAME_ITEM_NAME + "=" + OrderDdbTokens.VALUE_ITEM_NAME
        + ", " + OrderDdbTokens.NAME_ITEM_DESCRIPTION + "=" + OrderDdbTokens.VALUE_ITEM_DESCRIPTION
        + ", " + OrderDdbTokens.NAME_RECIPIENT_NAME + "="
        + OrderDdbTokens.VALUE_RECIPIENT_NAME
        + ", " + OrderDdbTokens.NAME_RECIPIENT_PHONE + "="
        + OrderDdbTokens.VALUE_RECIPIENT_PHONE
        + ", " + OrderDdbTokens.NAME_RECIPIENT_ADDRESS + "="
        + OrderDdbTokens.VALUE_RECIPIENT_ADDRESS
        + ", " + OrderDdbTokens.NAME_SHIPPING_MEMO + "="
        + OrderDdbTokens.VALUE_SHIPPING_MEMO
        + ", " + OrderDdbTokens.NAME_UPDATED_AT + "=" + OrderDdbTokens.VALUE_NOW
        + ", " + updateVerIncrement();
  }

  public static String updateSetPatchPayment() {
    return "SET " + OrderDdbTokens.NAME_QUANTITY + "=" + OrderDdbTokens.VALUE_QUANTITY
        + ", " + OrderDdbTokens.NAME_PAYMENT_KEY + "=" + OrderDdbTokens.VALUE_PAYMENT_KEY
        + ", " + OrderDdbTokens.NAME_PAYMENT_PROVIDER + "="
        + OrderDdbTokens.VALUE_PAYMENT_PROVIDER
        + ", " + OrderDdbTokens.NAME_PAYMENT_METHOD + "="
        + OrderDdbTokens.VALUE_PAYMENT_METHOD
        + ", " + OrderDdbTokens.NAME_AMOUNT + "=" + OrderDdbTokens.VALUE_AMOUNT
        + ", " + OrderDdbTokens.NAME_CURRENCY + "=" + OrderDdbTokens.VALUE_CURRENCY
        + ", " + OrderDdbTokens.NAME_UPDATED_AT + "=" + OrderDdbTokens.VALUE_NOW
        + ", " + updateVerIncrement();
  }

  public static String updateSetPrepareOverwriteCancel() {
    return "SET " + OrderDdbTokens.NAME_ST + " = " + OrderDdbTokens.VALUE_CANCEL
        + ", " + OrderDdbTokens.NAME_UPDATED_AT + " = " + OrderDdbTokens.VALUE_NOW
        + ", " + updateVerIncrement();
  }

  public static String updateSetCancel() {
    return "SET " + OrderDdbTokens.NAME_ST + " = " + OrderDdbTokens.VALUE_CANCELLED
        + ", " + OrderDdbTokens.NAME_CANCEL_REASON + " = " + OrderDdbTokens.VALUE_REASON
        + ", " + OrderDdbTokens.NAME_CANCEL_REASON_CODE + " = "
        + OrderDdbTokens.VALUE_REASON_CODE
        + ", " + OrderDdbTokens.NAME_CANCELLED_AT + " = " + OrderDdbTokens.VALUE_NOW
        + ", " + OrderDdbTokens.NAME_UPDATED_AT + " = " + OrderDdbTokens.VALUE_NOW
        + ", " + updateVerIncrement();
  }

  public static String updateSetOutboxPublished() {
    return "SET " + OrderDdbTokens.NAME_ST + "=" + OrderDdbTokens.VALUE_PUBLISHED
        + ", " + OrderDdbTokens.NAME_UPDATED_AT + "=" + OrderDdbTokens.VALUE_NOW;
  }

  public static String updateSetOutboxProcessing() {
    return "SET " + OrderDdbTokens.NAME_ST + "=" + OrderDdbTokens.VALUE_PROCESSING
        + ", " + OrderDdbTokens.NAME_UPDATED_AT + "=" + OrderDdbTokens.VALUE_NOW;
  }

  public static String updateSetOutboxDone() {
    return "SET " + OrderDdbTokens.NAME_ST + "=" + OrderDdbTokens.VALUE_DONE
        + ", " + OrderDdbTokens.NAME_UPDATED_AT + "=" + OrderDdbTokens.VALUE_NOW;
  }

  public static String updateSetOutboxFailed() {
    return "SET " + OrderDdbTokens.NAME_ST + "=" + OrderDdbTokens.VALUE_FAILED
        + ", " + OrderDdbTokens.NAME_LAST_ERROR + "=" + OrderDdbTokens.VALUE_ERROR
        + ", " + OrderDdbTokens.NAME_UPDATED_AT + "=" + OrderDdbTokens.VALUE_NOW;
  }

  public static String updateSetRefundDone() {
    return "SET " + OrderDdbTokens.NAME_ST + "=" + OrderDdbTokens.VALUE_REFUNDED
        + ", " + OrderDdbTokens.NAME_UPDATED_AT + "=" + OrderDdbTokens.VALUE_NOW
        + ", " + updateVerIncrement();
  }

  public static String updateSetRefundSync() {
    return "SET " + OrderDdbTokens.NAME_STATUS + " = " + OrderDdbTokens.VALUE_REFUNDING
        + ", " + OrderDdbTokens.NAME_CANCEL_CODE + " = " + OrderDdbTokens.VALUE_CANCEL_CODE
        + ", " + OrderDdbTokens.NAME_CANCELLED_AT + " = " + OrderDdbTokens.VALUE_NOW
        + ", " + OrderDdbTokens.NAME_UPDATED_AT + " = " + OrderDdbTokens.VALUE_NOW
        + ", " + OrderDdbTokens.NAME_IDEMPOTENCY_KEY + " = "
        + OrderDdbTokens.VALUE_IDEMPOTENCY_KEY
        + ", " + updateVerIncrement();
  }

  public static String updateSetSoftDeleteFields() {
    return "SET "
        + OrderDdbTokens.NAME_DELETED_AT + " = " + OrderDdbTokens.VALUE_DELETED_AT
        + ", " + OrderDdbTokens.NAME_IS_DELETED + " = " + OrderDdbTokens.VALUE_FLAG
        + ", " + OrderDdbTokens.NAME_UPDATED_AT + " = " + OrderDdbTokens.VALUE_UPDATED_AT
        + ", " + OrderDdbTokens.NAME_VER + " = " + OrderDdbTokens.NAME_VER
        + " + " + OrderDdbTokens.VALUE_VER_INCREMENT;
  }

  public static String updateRestoreFields() {
    return "REMOVE " + OrderDdbTokens.NAME_DELETED_AT
        + " SET " + OrderDdbTokens.NAME_IS_DELETED + " = " + OrderDdbTokens.VALUE_FLAG
        + ", " + OrderDdbTokens.NAME_UPDATED_AT + " = " + OrderDdbTokens.VALUE_UPDATED_AT
        + ", " + OrderDdbTokens.NAME_VER + " = " + OrderDdbTokens.NAME_VER
        + " + " + OrderDdbTokens.VALUE_VER_INCREMENT;
  }

  public static String projectionStatusSubIdempotencyKey() {
    return OrderDdbTokens.NAME_ST
        + ", " + OrderDdbTokens.NAME_SUB
        + ", " + OrderDdbTokens.NAME_IDEMPOTENCY_KEY;
  }

  public static String projectionStatusIdempotencyKey() {
    return OrderDdbTokens.NAME_ST
        + ", " + OrderDdbTokens.NAME_IDEMPOTENCY_KEY;
  }

  public static String projectionStatus() {
    return OrderDdbTokens.NAME_ST;
  }

  public static Map<String, String> namesForOrderFields() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID);
    names.put(OrderDdbTokens.NAME_ORDER_TYPE, OrderDdbSchema.FIELD_ORDER_TYPE);
    names.put(OrderDdbTokens.NAME_TARGET_ID, OrderDdbSchema.FIELD_TARGET_ID);
    names.put(OrderDdbTokens.NAME_QUANTITY, OrderDdbSchema.FIELD_QUANTITY);
    names.put(OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS);
    names.put(OrderDdbTokens.NAME_ST, OrderDdbSchema.FIELD_STATUS);
    names.put(OrderDdbTokens.NAME_ORDERED_SUB, OrderDdbSchema.FIELD_ORDERED_SUB);
    names.put(OrderDdbTokens.NAME_SUB, OrderDdbSchema.FIELD_ORDERED_SUB);
    names.put(OrderDdbTokens.NAME_IDEMPOTENCY_KEY, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY);
    names.put(OrderDdbTokens.NAME_PAYMENT_KEY, OrderDdbSchema.FIELD_PAYMENT_KEY);
    names.put(OrderDdbTokens.NAME_PAYMENT_PROVIDER, OrderDdbSchema.FIELD_PAYMENT_PROVIDER);
    names.put(OrderDdbTokens.NAME_PAYMENT_METHOD, OrderDdbSchema.FIELD_PAYMENT_METHOD);
    names.put(OrderDdbTokens.NAME_AMOUNT, OrderDdbSchema.FIELD_AMOUNT);
    names.put(OrderDdbTokens.NAME_CURRENCY, OrderDdbSchema.FIELD_CURRENCY);
    names.put(OrderDdbTokens.NAME_RECIPIENT_NAME, OrderDdbSchema.FIELD_RECIPIENT_NAME);
    names.put(OrderDdbTokens.NAME_RECIPIENT_PHONE, OrderDdbSchema.FIELD_RECIPIENT_PHONE_NUMBER);
    names.put(OrderDdbTokens.NAME_RECIPIENT_ADDRESS, OrderDdbSchema.FIELD_RECIPIENT_ADDRESS);
    names.put(OrderDdbTokens.NAME_SHIPPING_MEMO, OrderDdbSchema.FIELD_SHIPPING_MEMO);
    names.put(OrderDdbTokens.NAME_CANCELLED_AT, OrderDdbSchema.FIELD_CANCELLED_AT);
    names.put(OrderDdbTokens.NAME_CANCEL_REASON, OrderDdbSchema.FIELD_CANCEL_REASON);
    names.put(OrderDdbTokens.NAME_CANCEL_REASON_CODE, OrderDdbSchema.FIELD_CANCEL_REASON_CODE);
    names.put(OrderDdbTokens.NAME_CANCEL_CODE, OrderDdbSchema.FIELD_CANCEL_CODE);
    names.put(OrderDdbTokens.NAME_DELETED_AT, OrderDdbSchema.FIELD_DELETED_AT);
    names.put(OrderDdbTokens.NAME_IS_DELETED, OrderDdbSchema.FIELD_IS_DELETED);
    names.put(OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT);
    names.put(OrderDdbTokens.NAME_VER, OrderDdbSchema.FIELD_VER);
    names.put(OrderDdbTokens.NAME_PAID_AT, OrderDdbSchema.FIELD_PAID_AT);
    return names;
  }

  public static Map<String, String> namesForOutboxFields() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(OrderDdbTokens.NAME_ID, OrderDdbSchema.OUTBOX_FIELD_ID);
    names.put(OrderDdbTokens.NAME_ORDER_TYPE, OrderDdbSchema.OUTBOX_FIELD_ORDER_TYPE);
    names.put(OrderDdbTokens.NAME_TARGET_ID, OrderDdbSchema.OUTBOX_FIELD_TARGET_ID);
    names.put(OrderDdbTokens.NAME_QUANTITY, OrderDdbSchema.OUTBOX_FIELD_QTY);
    names.put(OrderDdbTokens.NAME_STATUS, OrderDdbSchema.OUTBOX_FIELD_STATUS);
    names.put(OrderDdbTokens.NAME_ST, OrderDdbSchema.OUTBOX_FIELD_STATUS);
    names.put(OrderDdbTokens.NAME_ORDERED_SUB, OrderDdbSchema.OUTBOX_FIELD_ORDERED_SUB);
    names.put(OrderDdbTokens.NAME_SUB, OrderDdbSchema.OUTBOX_FIELD_ORDERED_SUB);
    names.put(OrderDdbTokens.NAME_IDEMPOTENCY_KEY, OrderDdbSchema.OUTBOX_FIELD_IDEMPOTENCY_KEY);
    names.put(OrderDdbTokens.NAME_PAYMENT_KEY, OrderDdbSchema.OUTBOX_FIELD_PAYMENT_KEY);
    names.put(OrderDdbTokens.NAME_AMOUNT, OrderDdbSchema.OUTBOX_FIELD_AMOUNT);
    names.put(OrderDdbTokens.NAME_CURRENCY, OrderDdbSchema.OUTBOX_FIELD_CURRENCY);
    names.put(OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.OUTBOX_FIELD_UPDATED_AT);
    names.put(OrderDdbTokens.NAME_LAST_ERROR, OrderDdbSchema.OUTBOX_FIELD_LAST_ERROR);
    return names;
  }

  public static String nameOfOrderField(String field) {
    for (Map.Entry<String, String> entry : namesForOrderFields().entrySet()) {
      if (entry.getValue().equals(field)) {
        return entry.getKey();
      }
    }
    throw new IllegalArgumentException("Unsupported order field: " + field);
  }

  public static String valuePrepare() {
    return OrderDdbTokens.VALUE_PREPARE;
  }

  public static String valuePaymentPending() {
    return OrderDdbTokens.VALUE_PAYMENT_PENDING;
  }

  public static String valueCancelled() {
    return OrderDdbTokens.VALUE_CANCELLED;
  }

  public static String valueCompleted() {
    return OrderDdbTokens.VALUE_COMPLETED;
  }

  public static String valueConfirmed() {
    return OrderDdbTokens.VALUE_CONFIRMED;
  }

  public static String valueRefunded() {
    return OrderDdbTokens.VALUE_REFUNDED;
  }

  public static String valueRejected() {
    return OrderDdbTokens.VALUE_REJECTED;
  }

  public static String valuePaid() {
    return OrderDdbTokens.VALUE_PAID;
  }

  public static String valuePaidAt() {
    return OrderDdbTokens.VALUE_PAID_AT;
  }

  public static String valueNow() {
    return OrderDdbTokens.VALUE_NOW;
  }

  public static String valueSub() {
    return OrderDdbTokens.VALUE_SUB;
  }

  public static String valueIdempotencyKey() {
    return OrderDdbTokens.VALUE_IDEMPOTENCY_KEY;
  }

  public static String valueTargetId() {
    return OrderDdbTokens.VALUE_TARGET_ID;
  }

  public static String valueOrderType() {
    return OrderDdbTokens.VALUE_ORDER_TYPE;
  }

  public static String valueQuantity() {
    return OrderDdbTokens.VALUE_QUANTITY;
  }

  public static String valuePaymentKey() {
    return OrderDdbTokens.VALUE_PAYMENT_KEY;
  }

  public static String valuePaymentProvider() {
    return OrderDdbTokens.VALUE_PAYMENT_PROVIDER;
  }

  public static String valuePaymentMethod() {
    return OrderDdbTokens.VALUE_PAYMENT_METHOD;
  }

  public static String valueAmount() {
    return OrderDdbTokens.VALUE_AMOUNT;
  }

  public static String valueCurrency() {
    return OrderDdbTokens.VALUE_CURRENCY;
  }

  public static String valueRecipientName() {
    return OrderDdbTokens.VALUE_RECIPIENT_NAME;
  }

  public static String valueRecipientPhone() {
    return OrderDdbTokens.VALUE_RECIPIENT_PHONE;
  }

  public static String valueRecipientAddress() {
    return OrderDdbTokens.VALUE_RECIPIENT_ADDRESS;
  }

  public static String valueShippingMemo() {
    return OrderDdbTokens.VALUE_SHIPPING_MEMO;
  }

  public static String valueCancel() {
    return OrderDdbTokens.VALUE_CANCEL;
  }

  public static String valueReason() {
    return OrderDdbTokens.VALUE_REASON;
  }

  public static String valueReasonCode() {
    return OrderDdbTokens.VALUE_REASON_CODE;
  }

  public static String valuePending() {
    return OrderDdbTokens.VALUE_PENDING;
  }

  public static String valuePublished() {
    return OrderDdbTokens.VALUE_PUBLISHED;
  }

  public static String valueProcessing() {
    return OrderDdbTokens.VALUE_PROCESSING;
  }

  public static String valueDone() {
    return OrderDdbTokens.VALUE_DONE;
  }

  public static String valueFailed() {
    return OrderDdbTokens.VALUE_FAILED;
  }

  public static String valueError() {
    return OrderDdbTokens.VALUE_ERROR;
  }

  public static String valueRefunding() {
    return OrderDdbTokens.VALUE_REFUNDING;
  }

  public static String valueShipping() {
    return OrderDdbTokens.VALUE_SHIPPING;
  }

  public static String valueCancelCode() {
    return OrderDdbTokens.VALUE_CANCEL_CODE;
  }

  public static String valueFalse() {
    return OrderDdbTokens.VALUE_FALSE;
  }

  public static String valueOrderedSub() {
    return OrderDdbTokens.VALUE_ORDERED_SUB;
  }

  public static String valueItemOwnerSub() {
    return OrderDdbTokens.VALUE_ITEM_OWNER_SUB;
  }

  public static String valuePrefix() {
    return OrderDdbTokens.VALUE_VALUE_PREFIX;
  }

  public static String valueStatus() {
    return OrderDdbTokens.VALUE_STATUS;
  }

  public static String valueDeletedAt() {
    return OrderDdbTokens.VALUE_DELETED_AT;
  }

  public static String valueFlag() {
    return OrderDdbTokens.VALUE_FLAG;
  }

  public static String valueUpdatedAt() {
    return OrderDdbTokens.VALUE_UPDATED_AT;
  }

  public static String valueExpectedFlag() {
    return OrderDdbTokens.VALUE_EXPECTED_FLAG;
  }

  public static String valueExpectedVer() {
    return OrderDdbTokens.VALUE_EXPECTED_VER;
  }

  public static String valueInitialVer() {
    return OrderDdbTokens.VALUE_INITIAL_VER;
  }

  public static String valueVerIncrement() {
    return OrderDdbTokens.VALUE_VER_INCREMENT;
  }
}

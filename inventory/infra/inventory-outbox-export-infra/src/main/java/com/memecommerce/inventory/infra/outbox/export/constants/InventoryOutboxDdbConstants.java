package com.memecommerce.inventory.infra.outbox.export.constants;

public final class InventoryOutboxDdbConstants {
  private InventoryOutboxDdbConstants() {}

  public static final String FIELD_ID = "id";
  public static final String FIELD_TYPE = "type";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_ORDER_ID = "orderId";
  public static final String FIELD_PRODUCT_ID = "productId";
  public static final String FIELD_ORDERED_SUB = "orderedSub";
  public static final String FIELD_IDEMPOTENCY_KEY = "idempotencyKey";
  public static final String FIELD_QTY = "qty";
  public static final String FIELD_INVENTORY_ACTION = "inventoryAction";
  public static final String FIELD_APPLIED_DELTA = "appliedDelta";
  public static final String FIELD_INVENTORY_ROLLBACK_FAILED = "inventoryRollbackFailed";
  public static final String FIELD_HOLD_ROLLBACK_FAILED = "holdRollbackFailed";
  public static final String FIELD_PAYLOAD = "payload";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_LAST_ERROR = "lastError";

  public static final String NAME_ID = "#id";

  public static final String CONDITION_ATTRIBUTE_NOT_EXISTS_ID =
      "attribute_not_exists(" + NAME_ID + ")";

  public static final String STATUS_PENDING = "PENDING";

  public static final String TYPE_CONFIRM_PAYMENT = "INVENTORY_CONFIRM_PAYMENT";
  public static final String TYPE_PREPARE = "INVENTORY_PREPARE";
  public static final String TYPE_COMPENSATE_PREPARE = "INVENTORY_COMPENSATE_PREPARE";
  public static final String TYPE_REFUND = "INVENTORY_REFUND";

  public static final String ACTION_INCREASE_RESERVED = "INCREASE_RESERVED";
  public static final String ACTION_DECREASE_RESERVED = "DECREASE_RESERVED";
  public static final String ACTION_CONSUME_RESERVED_QTY = "CONSUME_RESERVED_QTY";
  public static final String ACTION_REFUND_RESTOCK = "REFUND_RESTOCK";

  public static final String ID_DELIMITER = "#";
  public static final String EMPTY = "";
}

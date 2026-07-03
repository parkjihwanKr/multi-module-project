package com.memecommerce.reservation.infra.event.export.ddb.schema;

public class InventoryReservationOutboxDdbSchema {
  public InventoryReservationOutboxDdbSchema(){}
  public static final String FIELD_TYPE = "type";
  public static final String FIELD_ORDER_ID = "orderId";
  public static final String FIELD_PRODUCT_ID = "productId";
  public static final String FIELD_ORDERED_SUB = "orderedSub";
  public static final String FIELD_IDEMPOTENCY_KEY = "idempotencyKey";
  public static final String FIELD_QTY = "qty";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String TYPE_HOLD = "INVENTORY_RESERVATION_HOLD";
  public static final String TYPE_CONFIRM = "INVENTORY_RESERVATION_CONFIRM";
  public static final String TYPE_RELEASE = "INVENTORY_RESERVATION_RELEASE";
  public static final String EMPTY = "";
  public static final String ID_DELIMITER = "#";

  public static final String FIELD_ID = "id";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_PAYLOAD = "payload";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_LAST_ERROR = "lastError";
  public static final String STATUS_PENDING = "PENDING";
}

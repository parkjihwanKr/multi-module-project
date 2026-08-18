package com.memecommerce.payment.infra.constants;

public final class PaymentOutboxDdbConstants {
  private PaymentOutboxDdbConstants() {}

  public static final String FIELD_ID = "id";
  public static final String FIELD_EVENT_TYPE = "eventType";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_PAYMENT_ID = "paymentId";
  public static final String FIELD_TARGET_TYPE = "targetType";
  public static final String FIELD_TARGET_ID = "targetId";
  public static final String FIELD_ORDER_ID = "orderId";
  public static final String FIELD_ORDERED_SUB = "orderedSub";
  public static final String FIELD_IDEMPOTENCY_KEY = "idempotencyKey";
  public static final String FIELD_TARGET_ITEM_ID = "targetItemId";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_VER = "ver";

  public static final String NAME_ID = "#id";
  public static final String NAME_STATUS = "#status";
  public static final String NAME_UPDATED_AT = "#updatedAt";
  public static final String NAME_VER = "#ver";

  public static final String VALUE_TO_STATUS = ":toStatus";
  public static final String VALUE_EXPECTED_STATUS = ":expected";
  public static final String VALUE_EXPECTED_VER = ":expectedVer";
  public static final String VALUE_NOW = ":now";
  public static final String VALUE_VER_INCREMENT = ":inc";

  public static final String UPDATE_STATUS_AND_VERSION =
      "SET "
          + NAME_STATUS
          + " = "
          + VALUE_TO_STATUS
          + ", "
          + NAME_UPDATED_AT
          + " = "
          + VALUE_NOW
          + ", "
          + NAME_VER
          + " = "
          + NAME_VER
          + " + "
          + VALUE_VER_INCREMENT;

  public static final String CONDITION_STATUS_AND_VERSION_MATCH =
      "attribute_exists("
          + NAME_ID
          + ") AND "
          + NAME_STATUS
          + " = "
          + VALUE_EXPECTED_STATUS
          + " AND "
          + NAME_VER
          + " = "
          + VALUE_EXPECTED_VER;

  public static final String CONDITION_ID_NOT_EXISTS =
      "attribute_not_exists(" + NAME_ID + ")";

  public static final String CONDITION_PENDING_EXISTS =
      "attribute_exists("
          + NAME_ID
          + ") AND "
          + NAME_STATUS
          + " = "
          + VALUE_EXPECTED_STATUS;

  public static final String UPDATE_STATUS_ONLY =
      "SET "
          + NAME_STATUS
          + " = "
          + VALUE_TO_STATUS
          + ", "
          + NAME_UPDATED_AT
          + " = "
          + VALUE_NOW
          + " ADD "
          + NAME_VER
          + " "
          + VALUE_VER_INCREMENT;
}

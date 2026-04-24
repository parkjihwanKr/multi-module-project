package com.memecommerce.order.infra.constants;

public final class OrderDdbConstants {
  private OrderDdbConstants() {}

  public static final String FIELD_ID = "id";
  public static final String FIELD_PRODUCT_ID = "productId";
  public static final String FIELD_PRICE = "price";
  public static final String FIELD_TOTAL_PRICE = "totalPrice";
  public static final String FIELD_QUANTITY = "quantity";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_PAID_AT = "paidAt";
  public static final String FIELD_VER = "ver";
  public static final String FIELD_ORDERED_SUB = "orderedSub";
  public static final String FIELD_PRODUCT_OWNER_SUB = "productOwnerSub";
  public static final String FIELD_PRODUCT_OWNER_NICKNAME = "productOwnerNickname";
  public static final String FIELD_PRODUCT_COVER_IMAGE_KEY = "productCoverImageKey";
  public static final String FIELD_PRODUCT_NAME = "productName";
  public static final String FIELD_PRODUCT_DESCRIPTION = "productDescription";
  public static final String FIELD_IDEMPOTENCY_KEY = "idempotencyKey";
  public static final String FIELD_PAYMENT_PROVIDER = "paymentProvider";
  public static final String FIELD_PAYMENT_METHOD = "paymentMethod";
  public static final String FIELD_CANCELLED_AT = "cancelledAt";
  public static final String FIELD_CANCEL_REASON = "cancelReason";
  public static final String FIELD_IS_DELETED = "isDeleted";
  public static final String FIELD_DELETED_AT = "deletedAt";
  public static final String FIELD_RECIPIENT_NAME = "recipientName";
  public static final String FIELD_RECIPIENT_PHONE_NUMBER = "recipientPhoneNumber";
  public static final String FIELD_RECIPIENT_ADDRESS = "recipientAddress";
  public static final String FIELD_SHIPPING_MEMO = "shippingMemo";

  public static final String NAME_ID = "#id";
  public static final String NAME_STATUS = "#status";
  public static final String NAME_DELETED_AT = "#deletedAt";
  public static final String NAME_IS_DELETED = "#isDeleted";
  public static final String NAME_UPDATED_AT = "#updatedAt";
  public static final String NAME_VER = "#ver";

  public static final String VALUE_STATUS = ":status";
  public static final String VALUE_DELETED_AT = ":deletedAt";
  public static final String VALUE_FLAG = ":flag";
  public static final String VALUE_UPDATED_AT = ":updatedAt";
  public static final String VALUE_EXPECTED_FLAG = ":expectedFlag";
  public static final String VALUE_EXPECTED_VER = ":expectedVer";
  public static final String VALUE_VER_INCREMENT = ":verIncrement";

  public static final String CONDITION_ATTRIBUTE_EXISTS_ID =
      "attribute_exists(" + FIELD_ID + ")";
  public static final String CONDITION_SOFT_DELETE_ALLOWED =
      "attribute_exists(" + FIELD_ID + ") AND (attribute_not_exists(" + NAME_IS_DELETED + ") OR "
          + NAME_IS_DELETED + " = " + VALUE_EXPECTED_FLAG + ")";
  public static final String CONDITION_RESTORE_ALLOWED =
      "attribute_exists(" + FIELD_ID + ") AND " + NAME_IS_DELETED + " = " + VALUE_EXPECTED_FLAG;
  public static final String CONDITION_VERSION_MATCH =
      NAME_VER + " = " + VALUE_EXPECTED_VER;

  public static final String UPDATE_SET_STATUS =
      "SET " + NAME_STATUS + " = " + VALUE_STATUS;
  public static final String UPDATE_SET_SOFT_DELETE_FIELDS =
      "SET "
          + NAME_DELETED_AT + " = " + VALUE_DELETED_AT
          + ", " + NAME_IS_DELETED + " = " + VALUE_FLAG
          + ", " + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT
          + ", " + NAME_VER + " = " + NAME_VER + " + " + VALUE_VER_INCREMENT;
  public static final String UPDATE_RESTORE_FIELDS =
      "REMOVE " + NAME_DELETED_AT
          + " SET " + NAME_IS_DELETED + " = " + VALUE_FLAG
          + ", " + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT
          + ", " + NAME_VER + " = " + NAME_VER + " + " + VALUE_VER_INCREMENT;
}

package com.memecommerce.inventory.infra.consumer.event.constants;

public final class InventoryDdbConstants {
  private InventoryDdbConstants() {}

  public static final String FIELD_ID = "id";
  public static final String FIELD_PRODUCT_ID = "productId";
  public static final String FIELD_AVAILABLE_QTY = "availableQty";
  public static final String FIELD_RESERVED_QTY = "reservedQty";
  public static final String FIELD_TOTAL_QTY = "totalQty";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_VER = "ver";
  public static final String FIELD_REFUND_RESTOCK_KEYS = "refundRestockKeys";

  public static final String NAME_PK = "#pk";
  public static final String NAME_AVAILABLE_QTY = "#avail";
  public static final String NAME_RESERVED_QTY = "#reserved";
  public static final String NAME_TOTAL_QTY = "#total";
  public static final String NAME_UPDATED_AT = "#updatedAt";
  public static final String NAME_VER = "#ver";
  public static final String NAME_REFUND_RESTOCK_KEYS = "#refundKeys";

  public static final String VALUE_QTY = ":q";
  public static final String VALUE_ZERO = ":zero";
  public static final String VALUE_ONE = ":one";
  public static final String VALUE_NOW = ":now";
  public static final String VALUE_AVAILABLE_QTY = ":a";
  public static final String VALUE_RESERVED_QTY = ":r";
  public static final String VALUE_TOTAL_QTY = ":t";
  public static final String VALUE_REFUND_KEY = ":refundKey";
  public static final String VALUE_REFUND_KEY_SET = ":refundKeySet";

  public static final String CONDITION_EXISTS =
      "attribute_exists(#pk)";
  public static final String CONDITION_NOT_EXISTS =
      "attribute_not_exists(#pk)";
  public static final String CONDITION_EXISTS_AND_AVAILABLE_GTE_QTY =
      "attribute_exists(#pk) AND attribute_exists(#avail) AND #avail >= :q";
  public static final String CONDITION_EXISTS_AND_RESERVED_GTE_QTY =
      "attribute_exists(#pk) AND attribute_exists(#reserved) AND #reserved >= :q";
  public static final String CONDITION_EXISTS_AND_AVAILABLE_DIRECT_GTE_QTY =
      "attribute_exists(#pk) AND #avail >= :q";
  public static final String CONDITION_REFUND_RESTOCK_NOT_PROCESSED =
      "attribute_exists(#pk) AND (attribute_not_exists(#refundKeys) "
          + "OR NOT contains(#refundKeys, :refundKey))";

  public static final String UPDATE_INCREASE_AVAILABLE =
      "SET #avail = if_not_exists(#avail, :zero) + :q, #updatedAt = :now";
  public static final String UPDATE_DECREASE_AVAILABLE =
      "SET #avail = if_not_exists(#avail, :zero) - :q, #updatedAt = :now";
  public static final String UPDATE_RESERVE =
      "SET #avail = if_not_exists(#avail, :zero) - :q, "
          + "#reserved = if_not_exists(#reserved, :zero) + :q, "
          + "#updatedAt = :now";
  public static final String UPDATE_CONSUME =
      "SET #reserved = if_not_exists(#reserved, :zero) - :q, #updatedAt = :now";
  public static final String UPDATE_RELEASE =
      "SET #avail = if_not_exists(#avail, :zero) + :q, "
          + "#reserved = if_not_exists(#reserved, :zero) - :q, "
          + "#updatedAt = :now";
  public static final String UPDATE_REFUND_RESTOCK =
      "SET #avail = if_not_exists(#avail, :zero) + :q, #updatedAt = :now "
          + "ADD #refundKeys :refundKeySet";
  public static final String UPDATE_INCREASE_AVAILABLE_WITH_VER =
      "SET #avail = #avail + :q, #updatedAt = :now, "
          + "#ver = if_not_exists(#ver,:zero) + :one";
  public static final String UPDATE_DECREASE_AVAILABLE_WITH_VER =
      "SET #avail = #avail - :q, #updatedAt = :now, "
          + "#ver = if_not_exists(#ver,:zero) + :one";
  public static final String UPDATE_OVERWRITE_STOCK_WITH_VER =
      "SET #avail = :a, #reserved = :r, #total = :t, #updatedAt = :now, "
          + "#ver = if_not_exists(#ver,:zero) + :one";
}

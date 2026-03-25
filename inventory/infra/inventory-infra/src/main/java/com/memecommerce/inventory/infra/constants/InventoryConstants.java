package com.memecommerce.inventory.infra.constants;

public final class InventoryConstants {

  private InventoryConstants() {}

  // DynamoDB attribute names (must match Inventory entity annotations)
  public static final String PRODUCT_ID = "productId";
  public static final String AVAILABLE_QTY = "availableQty";
  public static final String RESERVED_QTY = "reservedQty";
  public static final String TOTAL_QTY = "totalQty";
  public static final String CREATED_AT = "createdAt";
  public static final String UPDATED_AT = "updatedAt";
  public static final String VER = "ver";
}

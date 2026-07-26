package com.memecommerce.inventory.infra.export.constants;

import static com.memecommerce.inventory.infra.export.constants.InventoryDdbTokens.NAME_AVAILABLE_QTY;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbTokens.NAME_PRODUCT_ID;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbTokens.NAME_RESERVED_QTY;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbTokens.NAME_UPDATED_AT;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbTokens.NAME_VER;

public final class InventoryDdbExpressions {

  private InventoryDdbExpressions() {
  }

  public static final String PRODUCT_ID_EXISTS =
      "attribute_exists(" + NAME_PRODUCT_ID + ")";

  public static final String PRODUCT_ID_NOT_EXISTS =
      "attribute_not_exists(" + NAME_PRODUCT_ID + ")";

  public static final String CONDITION_AVAILABLE_QTY_AND_VER =
      PRODUCT_ID_EXISTS + " AND " + NAME_AVAILABLE_QTY + " >= :qty"
          + " AND (attribute_not_exists(" + NAME_VER + ") OR " + NAME_VER + " = :expectedVer)";

  public static final String CONDITION_RESERVED_QTY_AND_VER =
      PRODUCT_ID_EXISTS + " AND " + NAME_RESERVED_QTY + " >= :qty"
          + " AND (attribute_not_exists(" + NAME_VER + ") OR " + NAME_VER + " = :expectedVer)";

  public static final String UPDATE_RESERVE =
      "SET " + NAME_AVAILABLE_QTY + " = " + NAME_AVAILABLE_QTY + " - :qty, "
          + NAME_RESERVED_QTY + " = " + NAME_RESERVED_QTY + " + :qty, "
          + NAME_UPDATED_AT + " = :now, "
          + NAME_VER + " = if_not_exists(" + NAME_VER + ", :zero) + :one";

  public static final String UPDATE_RELEASE =
      "SET " + NAME_AVAILABLE_QTY + " = " + NAME_AVAILABLE_QTY + " + :qty, "
          + NAME_RESERVED_QTY + " = " + NAME_RESERVED_QTY + " - :qty, "
          + NAME_UPDATED_AT + " = :now, "
          + NAME_VER + " = if_not_exists(" + NAME_VER + ", :zero) + :one";
}

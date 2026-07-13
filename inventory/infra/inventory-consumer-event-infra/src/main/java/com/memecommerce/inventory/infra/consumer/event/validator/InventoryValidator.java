package com.memecommerce.inventory.infra.consumer.event.validator;

import com.memecommerce.inventory.domain.entity.Inventory;
import com.memecommerce.inventory.domain.exception.InventoryCustomException;
import com.memecommerce.inventory.domain.exception.InventoryExceptionCode;
import java.time.Instant;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class InventoryValidator {

  public void validDdb(DynamoDbClient ddb) {
    if (ddb == null) {
      throw new InventoryCustomException(InventoryExceptionCode.REQUIRED_DDB);
    }
  }

  public void validTable(String table) {
    if (table == null || table.isBlank()) {
      throw new InventoryCustomException(InventoryExceptionCode.REQUIRED_TABLE);
    }
  }

  public void validProductId(String productId) {
    if (productId == null || productId.isBlank()) {
      throw new InventoryCustomException(InventoryExceptionCode.REQUIRED_FIELDS, "productId");
    }
  }

  public void validPositiveQty(Long qty) {
    if (qty == null) {
      throw new InventoryCustomException(InventoryExceptionCode.REQUIRED_FIELDS, "qty");
    }
    if (qty <= 0) {
      throw new InventoryCustomException(InventoryExceptionCode.QUANTITY_IS_POSITIVE);
    }
  }

  public void validPositiveStock(long stock) {
    if (stock <= 0) {
      throw new InventoryCustomException(InventoryExceptionCode.QUANTITY_IS_POSITIVE);
    }
  }

  public void validNonNegativeStock(long stock) {
    if (stock < 0) {
      throw new InventoryCustomException(InventoryExceptionCode.QUANTITY_IS_POSITIVE);
    }
  }

  public void validNow(Instant now) {
    if (now == null) {
      throw new InventoryCustomException(InventoryExceptionCode.REQUIRED_FIELDS, "now");
    }
  }

  public void validInventory(Inventory inventory) {
    if (inventory == null) {
      throw new InventoryCustomException(InventoryExceptionCode.REQUIRED_OBJECT, "inventory");
    }
    validProductId(inventory.getProductId());
    if (inventory.getAvailableQty() == null) {
      throw new InventoryCustomException(InventoryExceptionCode.REQUIRED_FIELDS, "availableQty");
    }
  }
}

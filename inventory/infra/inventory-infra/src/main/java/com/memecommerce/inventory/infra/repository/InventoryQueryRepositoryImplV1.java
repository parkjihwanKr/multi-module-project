package com.memecommerce.inventory.infra.repository;

import com.memecommerce.inventory.domain.entity.Inventory;
import com.memecommerce.inventory.domain.exception.InventoryCustomException;
import com.memecommerce.inventory.domain.exception.InventoryExceptionCode;
import com.memecommerce.inventory.port.repository.InventoryQueryRepositoryV1;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.*;

public class InventoryQueryRepositoryImplV1 implements InventoryQueryRepositoryV1 {
  private final DynamoDbTable<Inventory> table;

  public InventoryQueryRepositoryImplV1(
      DynamoDbEnhancedClient enhanced, String inventoryTable) {
    if (enhanced == null)
      throw new InventoryCustomException(InventoryExceptionCode.REQUIRED_ENH_DDB);
    if (inventoryTable == null || inventoryTable.isBlank())
      throw new InventoryCustomException(InventoryExceptionCode.REQUIRED_TABLE);

    this.table = enhanced.table(inventoryTable, TableSchema.fromImmutableClass(Inventory.class));
  }

  @Override
  public Optional<Inventory> findById(String productId) {
    if (productId == null || productId.isBlank())
      throw new InventoryCustomException(
          InventoryExceptionCode.REQUIRED_FIELDS, "productId");
    Inventory item = table.getItem(keyOf(productId));
    return Optional.ofNullable(item);
  }

  private Key keyOf(String partitionKey){
    return Key.builder().partitionValue(partitionKey).build();
  }
}

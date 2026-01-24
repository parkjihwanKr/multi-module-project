package com.memecommerce.inventory.infra.repository;

import com.memecommerce.inventory.domain.entity.Inventory;
import com.memecommerce.inventory.domain.exception.InventoryCustomException;
import com.memecommerce.inventory.domain.exception.InventoryExceptionCode;
import com.memecommerce.inventory.port.repository.InventoryCrudRepositoryV1;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.*;
import software.amazon.awssdk.enhanced.dynamodb.model.PutItemEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

public class InventoryCrudRepositoryImplV1 implements InventoryCrudRepositoryV1 {

  private static final String PRODUCT_ID = "productId";

  private final DynamoDbTable<Inventory> table;

  public InventoryCrudRepositoryImplV1(
      DynamoDbEnhancedClient enhanced, String inventoryTable) {
    if (enhanced == null) throw new IllegalArgumentException("enhanced is required");
    if (inventoryTable == null || inventoryTable.isBlank())
      throw new IllegalArgumentException("inventoryTable is required");

    this.table = enhanced.table(inventoryTable, TableSchema.fromImmutableClass(Inventory.class));
  }

  @Override
  public Optional<Inventory> findById(String productId) {
    if (productId == null || productId.isBlank())
      throw new IllegalArgumentException("productId is required");
    Inventory item = table.getItem(Key.builder().partitionValue(productId).build());
    return Optional.ofNullable(item);
  }

  @Override
  public void create(Inventory inventory) {
    if (inventory == null) throw new IllegalArgumentException("inventory is required");
    if (inventory.getProductId() == null || inventory.getProductId().isBlank())
      throw new IllegalArgumentException("productId is required");

    // attribute_not_exists(productId)
    Expression condition = Expression.builder()
        .expression("attribute_not_exists(#pk)")
        .putExpressionName("#pk", PRODUCT_ID)
        .build();

    PutItemEnhancedRequest<Inventory> req = PutItemEnhancedRequest.builder(Inventory.class)
        .item(inventory)
        .conditionExpression(condition)
        .build();

    try {
      table.putItem(req);
    } catch (ConditionalCheckFailedException dup) {
      throw new InventoryCustomException(InventoryExceptionCode.ALREADY_EXISTS);
    }
  }

  @Override
  public void put(Inventory inventory) {
    if (inventory == null) throw new IllegalArgumentException("inventory is required");
    if (inventory.getProductId() == null || inventory.getProductId().isBlank())
      throw new IllegalArgumentException("productId is required");
    table.putItem(inventory);
  }
}

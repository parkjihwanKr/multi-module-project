package com.memecommerce.inventory.infra.repository;

import com.memecommerce.inventory.domain.entity.Inventory;
import com.memecommerce.inventory.domain.exception.InventoryCustomException;
import com.memecommerce.inventory.domain.exception.InventoryExceptionCode;
import com.memecommerce.inventory.port.repository.InventoryCrudRepositoryV1;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.*;
import software.amazon.awssdk.enhanced.dynamodb.model.PutItemEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.UpdateItemEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;

public class InventoryCrudRepositoryImplV1 implements InventoryCrudRepositoryV1 {
  private final DynamoDbTable<Inventory> table;

  public InventoryCrudRepositoryImplV1(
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

  @Override
  public void restock(Inventory inventory) {
    validObject(inventory);

    // attribute_not_exists(productId)
    Expression condition = Expression.builder()
        .expression("attribute_not_exists(#pk)")
        .putExpressionName("#pk", "productId")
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
    validObject(inventory);
    table.putItem(inventory);
  }

  private void validObject(Inventory inventory){
    if (inventory == null)
      throw new InventoryCustomException(
          InventoryExceptionCode.REQUIRED_OBJECT, "inventory");
    if (inventory.getProductId() == null || inventory.getProductId().isBlank())
      throw new InventoryCustomException(
          InventoryExceptionCode.REQUIRED_FIELDS, "productId");
  }

  private Key keyOf(String partitionKey){
    return Key.builder().partitionValue(partitionKey).build();
  }
}

package com.memecommerce.inventory.infra.repository;

import com.memecommerce.inventory.domain.entity.Inventory;
import com.memecommerce.inventory.domain.exception.InventoryCustomException;
import com.memecommerce.inventory.domain.exception.InventoryExceptionCode;
import com.memecommerce.inventory.infra.constants.InventoryDdbConstants;
import com.memecommerce.inventory.infra.mapper.InventoryItemMapper;
import com.memecommerce.inventory.infra.validator.InventoryValidator;
import com.memecommerce.inventory.port.repository.InventoryQueryRepositoryV1;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;

public class InventoryQueryRepositoryImplV1 implements InventoryQueryRepositoryV1 {
  private final DynamoDbClient ddb;
  private final String table;
  private final InventoryValidator validator;

  public InventoryQueryRepositoryImplV1(
      DynamoDbClient ddb, String table, InventoryValidator validator) {
    if (validator == null) {
      throw new InventoryCustomException(InventoryExceptionCode.REQUIRED_OBJECT, "validator");
    }
    validator.validDdb(ddb);
    validator.validTable(table);

    this.ddb = ddb;
    this.table = table;
    this.validator = validator;
  }

  @Override
  public Optional<Inventory> findById(String productId) {
    validator.validProductId(productId);

    GetItemResponse res = ddb.getItem(GetItemRequest.builder()
        .tableName(table)
        .key(Map.of(InventoryDdbConstants.FIELD_PRODUCT_ID, AttributeValue.fromS(productId)))
        .consistentRead(true)
        .build());

    if (res == null || !res.hasItem() || res.item() == null || res.item().isEmpty()) {
      return Optional.empty();
    }
    return Optional.of(InventoryItemMapper.toDomain(res.item()));
  }
}

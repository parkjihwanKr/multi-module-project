package com.memecommerce.reservation.infra.repository;

import com.memecommerce.reservation.domain.entity.InventoryReservation;
import com.memecommerce.reservation.domain.exception.InventoryReservationCustomException;
import com.memecommerce.reservation.domain.exception.InventoryReservationExceptionCode;
import com.memecommerce.reservation.port.repository.InventoryReservationQueryRepositoryV1;
import java.time.Instant;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;

public class InventoryReservationQueryRepositoryImplV1
    implements InventoryReservationQueryRepositoryV1 {

  private final DynamoDbTable<InventoryReservation> inventoryReservationTable;

  public InventoryReservationQueryRepositoryImplV1(
      DynamoDbEnhancedClient enhanced, String tableName) {
    this.inventoryReservationTable =
        enhanced.table(tableName, TableSchema.fromImmutableClass(InventoryReservation.class));
  }

  @Override
  public Optional<InventoryReservation> find(String orderId) {
    validateOrderId(orderId);
    return Optional.ofNullable(inventoryReservationTable.getItem(keyOf(orderId)));
  }

  @Override
  public Optional<InventoryReservation> findById(String orderId) {
    validateOrderId(orderId);
    return Optional.ofNullable(inventoryReservationTable.getItem(keyOf(orderId)));
  }

  @Override
  public Instant getTtl(String productId, String orderId) {
    validateOrderId(orderId);

    InventoryReservation item = inventoryReservationTable.getItem(keyOf(orderId));
    if (item == null || item.getTtl() == null) {
      return null;
    }

    return Instant.ofEpochSecond(item.getTtl());
  }

  private Key keyOf(String orderId) {
    return Key.builder().partitionValue(orderId).build();
  }

  private void validateOrderId(String orderId) {
    if (orderId == null || orderId.isBlank()) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REQUIRED_FIELDS, "orderId");
    }
  }
}
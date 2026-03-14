package com.memecommerce.reservation.infra.repository;

import com.memecommerce.reservation.domain.entity.InventoryReservation;
import com.memecommerce.reservation.domain.entity.InventoryReservationStatus;
import com.memecommerce.reservation.domain.exception.InventoryReservationCustomException;
import com.memecommerce.reservation.domain.exception.InventoryReservationExceptionCode;
import com.memecommerce.reservation.infra.constants.InventoryReservationConstants;
import com.memecommerce.reservation.port.repository.InventoryReservationCrudRepositoryV1;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.PutItemEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.UpdateItemEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;


public class InventoryReservationCrudRepositoryImplV1 implements
    InventoryReservationCrudRepositoryV1 {
  private final DynamoDbTable<InventoryReservation> inventoryReservationTable;

  public InventoryReservationCrudRepositoryImplV1(
      DynamoDbEnhancedClient enhanced, String tableName) {
    this.inventoryReservationTable = enhanced.table(
        tableName, TableSchema.fromImmutableClass(InventoryReservation.class));
  }

  @Override
  public Optional<InventoryReservation> find(String orderId){
    if(orderId == null || orderId.isEmpty())
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REQUIRED_FIELDS, "orderId");

    return Optional.ofNullable(inventoryReservationTable.getItem(keyOf(orderId)));
  }

  @Override
  public InventoryReservation update(InventoryReservation reservation) {
    if (reservation == null)
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REQUIRED_FIELDS, "reservation");

    inventoryReservationTable.updateItem(reservation);
    return reservation;
  }

  @Override
  public Optional<InventoryReservation> findById(String orderId) {
    return Optional.ofNullable(inventoryReservationTable.getItem(keyOf(orderId)));
  }

  @Override
  public void putIfAbsent(InventoryReservation reservation) {
    Expression condition = Expression.builder()
        .expression("attribute_not_exists(#pk)")
        .putExpressionName("#pk", InventoryReservationConstants.ORDER_ID)
        .build();

    PutItemEnhancedRequest<InventoryReservation> req =
        PutItemEnhancedRequest.builder(InventoryReservation.class)
            .item(reservation)
            .conditionExpression(condition)
            .build();

    inventoryReservationTable.putItem(req);
  }

  @Override
  public void overwriteHeldByIdem(
      InventoryReservation reservation, Long expectedVer, String expectedIdempotencyKey) {

    Expression condition = Expression.builder()
        .expression("attribute_exists(#pk) AND #ver = :v AND #idem = :k")
        .putExpressionName("#pk", InventoryReservationConstants.ORDER_ID)
        .putExpressionName("#ver", InventoryReservationConstants.VER)
        .putExpressionName("#idem", InventoryReservationConstants.IDEMPOTENCY_KEY)
        .putExpressionValue(":v", AttributeValue.builder().n(String.valueOf(expectedVer)).build())
        .putExpressionValue(":k", AttributeValue.builder().s(expectedIdempotencyKey).build())
        .build();

    UpdateItemEnhancedRequest<InventoryReservation> req =
        UpdateItemEnhancedRequest.builder(InventoryReservation.class)
            .item(reservation)
            .conditionExpression(condition)
            .build();

    inventoryReservationTable.updateItem(req);
  }

  @Override
  public void hold(InventoryReservation inventoryReservation) {
    Expression condition = Expression.builder()
        .expression("attribute_not_exists(#pk)")
        .putExpressionName("#pk", InventoryReservationConstants.ORDER_ID)
        .build();

    PutItemEnhancedRequest<InventoryReservation> req =
        PutItemEnhancedRequest.builder(InventoryReservation.class)
            .item(inventoryReservation)
            .conditionExpression(condition)
            .build();

    inventoryReservationTable.putItem(req);
  }
  
  @Override
  public void consume(InventoryReservation partial) {
    // key 검증 느낌(원본 유지)
    keyOf(partial.getOrderId());

    Expression condition = Expression.builder()
        .expression("attribute_exists(#pk) AND #status = :held")
        .putExpressionName("#pk", InventoryReservationConstants.ORDER_ID)
        .putExpressionName("#status", InventoryReservationConstants.STATUS)
        .putExpressionValue(":held", AttributeValue.builder().s("HELD").build())
        .build();

    UpdateItemEnhancedRequest<InventoryReservation> req =
        UpdateItemEnhancedRequest.builder(InventoryReservation.class)
            .item(partial)
            .conditionExpression(condition)
            .build();

    inventoryReservationTable.updateItem(req);
  }
  
  @Override
  public Instant getTtl(String productId, String orderId) {
    var item = inventoryReservationTable.getItem(keyOf(orderId));
    if (item == null) return null;

    long ttlSeconds = item.getTtl();
    return Instant.ofEpochSecond(ttlSeconds);
  }

  private Key keyOf(String partitionKey){
    return Key.builder().partitionValue(partitionKey).build();
  }
}

package com.memecommerce.reservation.infra.repository;

import com.memecommerce.reservation.domain.entity.InventoryReservation;
import com.memecommerce.reservation.port.repository.InventoryReservationRepositoryV1;
import java.time.Instant;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.PutItemEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.UpdateItemEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class InventoryReservationRepositoryImplV1 implements InventoryReservationRepositoryV1 {
  private final DynamoDbTable<InventoryReservation> table;
  // low-level client 추가
  private final DynamoDbClient dynamoDb;

  public InventoryReservationRepositoryImplV1(
      DynamoDbEnhancedClient enhanced, String tableName, DynamoDbClient dynamoDb) {
    this.table = enhanced.table(tableName, TableSchema.fromImmutableClass(InventoryReservation.class));
    this.dynamoDb = dynamoDb;
  }

  @Override
  public Optional<InventoryReservation> findById(String orderId) {
    return Optional.ofNullable(
        table.getItem(keyOf(orderId)));
  }

  @Override
  public void putIfAbsent(InventoryReservation reservation) {
    Expression condition = Expression.builder()
        .expression("attribute_not_exists(#pk)")
        .putExpressionName("#pk", "orderId")
        .build();

    PutItemEnhancedRequest<InventoryReservation> req =
        PutItemEnhancedRequest.builder(InventoryReservation.class)
            .item(reservation)
            .conditionExpression(condition)
            .build();

    table.putItem(req);
  }

  @Override
  public void overwriteHeldByIdem(
      InventoryReservation reservation, Long expectedVer, String expectedIdempotencyKey) {
    Expression condition = Expression.builder()
        .expression("attribute_exists(#pk) AND #ver = :v AND #idem = :k")
        .putExpressionName("#pk", "orderId")
        .putExpressionName("#ver", "ver")
        .putExpressionName("#idem", "idempotencyKey")
        .putExpressionValue(":v", AttributeValue.builder().n(String.valueOf(expectedVer)).build())
        .putExpressionValue(":k", AttributeValue.builder().s(expectedIdempotencyKey).build())
        .build();

    UpdateItemEnhancedRequest<InventoryReservation> req =
        UpdateItemEnhancedRequest.builder(InventoryReservation.class)
            .item(reservation)
            .conditionExpression(condition)
            .build();

    table.updateItem(req);
  }

  @Override
  public void hold(InventoryReservation inventoryReservation) {
    Expression condition = Expression.builder()
        .expression("attribute_not_exists(#pk)")
        .putExpressionName("#pk", "orderId")
        .build();

    PutItemEnhancedRequest<InventoryReservation> req = PutItemEnhancedRequest
        .builder(InventoryReservation.class)
        .item(inventoryReservation)
        .conditionExpression(condition)
        .build();

    table.putItem(req);
  }

  @Override
  public void consume(InventoryReservation partial) {
    keyOf(partial.getOrderId());

    Expression condition = Expression.builder()
        .expression("attribute_exists(#pk) AND #status = :held")
        .putExpressionName("#pk", "orderId")
        .putExpressionName("#status", "status")
        .putExpressionValue(":held", AttributeValue.builder().s("HELD").build())
        .build();

    UpdateItemEnhancedRequest<InventoryReservation> req =
        UpdateItemEnhancedRequest.builder(InventoryReservation.class)
            .item(partial)
            .conditionExpression(condition)
            .build();

    table.updateItem(req);
  }

  @Override
  public Instant getTtl(String productId, String orderId) {
    Key key = keyOf(orderId);
    var item = table.getItem(key);
    if (item == null) return null;

    long ttlSeconds = item.getTtl();
    return Instant.ofEpochSecond(ttlSeconds);
  }

  private static Key keyOf(String orderId){
    return Key.builder().partitionValue(orderId).build();
  }
}

package com.memecommerce.reservation.infra.repository;

import com.memecommerce.reservation.domain.entity.InventoryReservation;
import com.memecommerce.reservation.domain.exception.InventoryReservationCustomException;
import com.memecommerce.reservation.domain.exception.InventoryReservationExceptionCode;
import com.memecommerce.reservation.port.repository.InventoryReservationRepositoryV1;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.DeleteItemEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.PutItemEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.UpdateItemEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Delete;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

public class InventoryReservationRepositoryImplV1 implements InventoryReservationRepositoryV1 {
  private final DynamoDbTable<InventoryReservation> inventoryReservationTable;
  // low-level client 추가
  private final DynamoDbClient dynamoDb;

  public InventoryReservationRepositoryImplV1(
      DynamoDbEnhancedClient enhanced, String tableName, DynamoDbClient dynamoDb) {
    this.inventoryReservationTable = enhanced.table(tableName, TableSchema.fromImmutableClass(InventoryReservation.class));
    this.dynamoDb = dynamoDb;
  }

  @Override
  public Optional<InventoryReservation> findById(String orderId) {
    return Optional.ofNullable(
        inventoryReservationTable.getItem(keyOf(orderId)));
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

    inventoryReservationTable.putItem(req);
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

    inventoryReservationTable.updateItem(req);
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

    inventoryReservationTable.putItem(req);
  }

  @Override
  public void rehold(String prevId, InventoryReservation inventoryReservation) {
    // 1) 삭제
    String tableName = inventoryReservationTable.tableName();

    // 1) Delete(prev)
    Map<String, AttributeValue> prevKey = Map.of(
        "orderId", AttributeValue.builder().s(prevId).build()
    );

    Delete deletePrev = Delete.builder()
        .tableName(tableName)
        .key(prevKey)
        // 조건식 넣고 싶으면(더 엄격): attribute_exists(orderId) AND idempotencyKey = :prevIdem ...
        // 근데 그러면 재시도 때(prev가 이미 지워진 경우) 트랜잭션이 실패할 수 있어서 기본은 무조건 delete 추천
        .build();

    // 2) Put(new) - Enhanced schema로 item -> Map 변환
    Map<String, AttributeValue> newItem =
        inventoryReservationTable.tableSchema().itemToMap(inventoryReservation, /*ignoreNulls=*/ true);

    Map<String, String> names = Map.of(
        "#pk", "orderId",
        "#idem", "idempotencyKey"
    );

    Map<String, AttributeValue> values = Map.of(
        ":idem", AttributeValue.builder().s(inventoryReservation.getIdempotencyKey()).build()
    );

    Put putNew = Put.builder()
        .tableName(tableName)
        .item(newItem)
        // 새 orderId로 최초 hold만 허용 + 같은 idemKey 재시도는 허용
        .conditionExpression("attribute_not_exists(#pk) OR #idem = :idem")
        .expressionAttributeNames(names)
        .expressionAttributeValues(values)
        .build();

    try {
      dynamoDb.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder().delete(deletePrev).build(),
                  TransactWriteItem.builder().put(putNew).build()
              )
              .build()
      );
    } catch (TransactionCanceledException e) {
      // TODO: e.cancellationReasons() 있으면 reason별로 에러코드 분기 추천
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.TRANS_WRITE_CONFLICT
      );
    }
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

    inventoryReservationTable.updateItem(req);
  }

  @Override
  public Instant getTtl(String productId, String orderId) {
    Key key = keyOf(orderId);
    var item = inventoryReservationTable.getItem(key);
    if (item == null) return null;

    long ttlSeconds = item.getTtl();
    return Instant.ofEpochSecond(ttlSeconds);
  }

  private static Key keyOf(String orderId){
    return Key.builder().partitionValue(orderId).build();
  }
}

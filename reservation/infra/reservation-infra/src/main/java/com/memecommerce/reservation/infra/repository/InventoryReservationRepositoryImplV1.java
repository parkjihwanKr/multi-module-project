package com.memecommerce.reservation.infra.repository;

import static com.memecommerce.reservation.infra.constants.InventoryReservationConstants.IDEMPOTENCY_KEY;
import static com.memecommerce.reservation.infra.constants.InventoryReservationConstants.ORDER_ID;
import static com.memecommerce.reservation.infra.constants.InventoryReservationConstants.RELEASED_AT;
import static com.memecommerce.reservation.infra.constants.InventoryReservationConstants.STATUS;
import static com.memecommerce.reservation.infra.constants.InventoryReservationConstants.TTL;
import static com.memecommerce.reservation.infra.constants.InventoryReservationConstants.UPDATED_AT;
import static com.memecommerce.reservation.infra.constants.InventoryReservationConstants.VER;

import com.memecommerce.reservation.domain.entity.InventoryReservation;
import com.memecommerce.reservation.domain.entity.InventoryReservationStatus;
import com.memecommerce.reservation.domain.exception.InventoryReservationCustomException;
import com.memecommerce.reservation.domain.exception.InventoryReservationExceptionCode;
import com.memecommerce.reservation.port.repository.InventoryReservationRepositoryV1;
import java.time.Clock;
import java.time.Duration;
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
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.Delete;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

public class InventoryReservationRepositoryImplV1 implements InventoryReservationRepositoryV1 {

  private final DynamoDbTable<InventoryReservation> inventoryReservationTable;
  private final DynamoDbClient dynamoDb;

  public InventoryReservationRepositoryImplV1(
      DynamoDbEnhancedClient enhanced, String tableName, DynamoDbClient dynamoDb) {
    this.inventoryReservationTable =
        enhanced.table(tableName, TableSchema.fromImmutableClass(InventoryReservation.class));
    this.dynamoDb = dynamoDb;
  }

  @Override
  public Optional<InventoryReservation> findById(String orderId) {
    return Optional.ofNullable(inventoryReservationTable.getItem(keyOf(orderId)));
  }

  @Override
  public void putIfAbsent(InventoryReservation reservation) {
    Expression condition = Expression.builder()
        .expression("attribute_not_exists(#pk)")
        .putExpressionName("#pk", ORDER_ID)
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
        .putExpressionName("#pk", ORDER_ID)
        .putExpressionName("#ver", VER)
        .putExpressionName("#idem", IDEMPOTENCY_KEY)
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
        .putExpressionName("#pk", ORDER_ID)
        .build();

    PutItemEnhancedRequest<InventoryReservation> req =
        PutItemEnhancedRequest.builder(InventoryReservation.class)
            .item(inventoryReservation)
            .conditionExpression(condition)
            .build();

    inventoryReservationTable.putItem(req);
  }

  @Override
  public void rehold(String prevId, InventoryReservation inventoryReservation) {
    String tableName = inventoryReservationTable.tableName();

    // Delete(prev)
    Map<String, AttributeValue> prevKey = Map.of(
        ORDER_ID, AttributeValue.builder().s(prevId).build()
    );

    Delete deletePrev = Delete.builder()
        .tableName(tableName)
        .key(prevKey)
        .build();

    // Put(new)
    Map<String, AttributeValue> newItem =
        inventoryReservationTable.tableSchema().itemToMap(inventoryReservation, /*ignoreNulls=*/ true);

    Map<String, String> names = Map.of(
        "#pk", ORDER_ID,
        "#idem", IDEMPOTENCY_KEY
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
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.TRANS_WRITE_CONFLICT
      );
    }
  }

  @Override
  public void consume(InventoryReservation partial) {
    // NOTE: 기존 코드에 있던 keyOf 호출은 의미가 없으므로 제거 가능
    Expression condition = Expression.builder()
        .expression("attribute_exists(#pk) AND #status = :held")
        .putExpressionName("#pk", ORDER_ID)
        .putExpressionName("#status", STATUS)
        .putExpressionValue(":held", AttributeValue.builder()
            .s(InventoryReservationStatus.HELD.getCode()).build())
        .build();

    UpdateItemEnhancedRequest<InventoryReservation> req =
        UpdateItemEnhancedRequest.builder(InventoryReservation.class)
            .item(partial)
            .conditionExpression(condition)
            .build();

    inventoryReservationTable.updateItem(req);
  }

  @Override
  public InventoryReservation consume(
      String orderId, String idempotencyKey, Clock clock, Long expectedVer) {

    Map<String, AttributeValue> key = Map.of(
        ORDER_ID, AttributeValue.builder().s(orderId).build()
    );

    Map<String, String> names = Map.of(
        "#pk", ORDER_ID,
        "#status", STATUS,
        "#idem", IDEMPOTENCY_KEY,
        "#updatedAt", UPDATED_AT,
        "#ttl", TTL,
        "#ver", VER
    );

    Instant now = Instant.now(clock);
    long ttl7dEpochSec = now.plus(Duration.ofDays(7)).getEpochSecond();
    String nowMillis = Long.toString(now.toEpochMilli());
    long nextVer = expectedVer + 1;

    Map<String, AttributeValue> values = Map.of(
        ":held", AttributeValue.builder().s(InventoryReservationStatus.HELD.getCode()).build(),
        ":consume", AttributeValue.builder().s(InventoryReservationStatus.CONSUMED.getCode()).build(),
        ":idem", AttributeValue.builder().s(idempotencyKey).build(),
        ":now", AttributeValue.builder().n(nowMillis).build(),
        ":sevenDays", AttributeValue.builder().n(Long.toString(ttl7dEpochSec)).build(),
        ":expectedVer", AttributeValue.builder().n(Long.toString(expectedVer)).build(),
        ":nextVer", AttributeValue.builder().n(Long.toString(nextVer)).build()
    );

    String condition =
        "attribute_exists(#pk) AND #status = :held AND #idem = :idem AND #ver = :expectedVer";

    String update =
        "SET #status = :consume, #updatedAt = :now, #ttl = :sevenDays, #ver = :nextVer";

    try {
      dynamoDb.updateItem(b -> b
          .tableName(inventoryReservationTable.tableName())
          .key(key)
          .conditionExpression(condition)
          .updateExpression(update)
          .expressionAttributeNames(names)
          .expressionAttributeValues(values)
          .returnValues(ReturnValue.ALL_NEW)
      );

      return inventoryReservationTable.getItem(keyOf(orderId));

    } catch (ConditionalCheckFailedException e) {
      InventoryReservation current = inventoryReservationTable.getItem(keyOf(orderId));
      if (current == null)
        throw new InventoryReservationCustomException(InventoryReservationExceptionCode.NOT_FOUND);

      if (current.getStatus() == InventoryReservationStatus.CONSUMED) {
        if (idempotencyKey != null && idempotencyKey.equals(current.getIdempotencyKey()))
          return current; // 멱등 성공
        throw new InventoryReservationCustomException(InventoryReservationExceptionCode.IDEMPOTENCY_MISMATCH);
      }

      if (current.getStatus() != InventoryReservationStatus.HELD)
        throw new InventoryReservationCustomException(InventoryReservationExceptionCode.NOT_HELD_STATUS);

      if (idempotencyKey != null && !idempotencyKey.equals(current.getIdempotencyKey()))
        throw new InventoryReservationCustomException(InventoryReservationExceptionCode.IDEMPOTENCY_MISMATCH);

      throw new InventoryReservationCustomException(InventoryReservationExceptionCode.CONFLICT);
    }
  }

  @Override
  public Instant getTtl(String productId, String orderId) {
    InventoryReservation item = inventoryReservationTable.getItem(keyOf(orderId));
    if (item == null) return null;

    Long ttlSeconds = item.getTtl();
    if (ttlSeconds == null) return null;
    return Instant.ofEpochSecond(ttlSeconds);
  }

  @Override
  public InventoryReservation release(
      String orderId, String idempotencyKey, Clock clock, Long expectedVer) {

    String tableName = inventoryReservationTable.tableName();

    Map<String, AttributeValue> key = Map.of(
        ORDER_ID, AttributeValue.builder().s(orderId).build()
    );

    Map<String, String> names = Map.of(
        "#pk", ORDER_ID,
        "#status", STATUS,
        "#idem", IDEMPOTENCY_KEY,
        "#releasedAt", RELEASED_AT,
        "#updatedAt", UPDATED_AT,
        "#ttl", TTL,
        "#ver", VER
    );

    Instant now = Instant.now(clock);
    String nowMillis = Long.toString(now.toEpochMilli());
    long nextVer = expectedVer + 1;

    Map<String, AttributeValue> values = Map.of(
        ":held", AttributeValue.builder().s(InventoryReservationStatus.HELD.getCode()).build(),
        ":released", AttributeValue.builder().s(InventoryReservationStatus.RELEASED.getCode()).build(),
        ":idem", AttributeValue.builder().s(idempotencyKey).build(),
        ":now", AttributeValue.builder().n(nowMillis).build(),
        ":ttl0", AttributeValue.builder().n("0").build(),
        ":expectedVer", AttributeValue.builder().n(Long.toString(expectedVer)).build(),
        ":nextVer", AttributeValue.builder().n(Long.toString(nextVer)).build()
    );

    String condition =
        "attribute_exists(#pk) AND #status = :held AND #idem = :idem AND #ver = :expectedVer";

    String update =
        "SET #status = :released, #releasedAt = :now, #updatedAt = :now, #ttl = :ttl0, #ver = :nextVer";

    try {
      dynamoDb.updateItem(b -> b
          .tableName(tableName)
          .key(key)
          .conditionExpression(condition)
          .updateExpression(update)
          .expressionAttributeNames(names)
          .expressionAttributeValues(values)
          .returnValues(ReturnValue.ALL_NEW)
      );

      return inventoryReservationTable.getItem(keyOf(orderId));

    } catch (ConditionalCheckFailedException e) {
      InventoryReservation current = inventoryReservationTable.getItem(keyOf(orderId));
      if (current == null)
        throw new InventoryReservationCustomException(InventoryReservationExceptionCode.NOT_FOUND);

      if (current.getStatus() == InventoryReservationStatus.RELEASED) {
        if (idempotencyKey != null && idempotencyKey.equals(current.getIdempotencyKey()))
          return current; // 멱등 성공
        throw new InventoryReservationCustomException(InventoryReservationExceptionCode.IDEMPOTENCY_MISMATCH);
      }

      if (current.getStatus() != InventoryReservationStatus.HELD)
        throw new InventoryReservationCustomException(InventoryReservationExceptionCode.NOT_HELD_STATUS);

      if (idempotencyKey != null && !idempotencyKey.equals(current.getIdempotencyKey()))
        throw new InventoryReservationCustomException(InventoryReservationExceptionCode.IDEMPOTENCY_MISMATCH);

      throw new InventoryReservationCustomException(InventoryReservationExceptionCode.CONFLICT);
    }
  }

  private static Key keyOf(String orderId) {
    return Key.builder().partitionValue(orderId).build();
  }
}

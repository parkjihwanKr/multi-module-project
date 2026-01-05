package com.memecommerce.order.infra.txn;

import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.repository.OrderTxnRepositoryV1;
import com.memecommerce.order.port.usecase.PrepareTxnCommand;
import com.memecommerce.order.port.usecase.PrepareTxnResult;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.ReturnValuesOnConditionCheckFailure;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.Update;

@RequiredArgsConstructor
public class OrderTxnRepositoryImplV1 implements OrderTxnRepositoryV1 {
  private final DynamoDbClient dynamoDb;
  private final Clock clock;
  private final String orderTable;
  private final String reservationTable;
  private final String inventoryTable;

  @Override
  public PrepareTxnResult prepare(PrepareTxnCommand cmd) {
    // now
    Instant now = Instant.now(clock);
    Instant expiresAt = now.plus(cmd.getHoldTtl());

    // 1) Put Order (PREPARE) - must not exist
    Put putOrder = Put.builder()
        .tableName(orderTable)
        .item(orderItemForPrepare(cmd, now))
        .conditionExpression("attribute_not_exists(#pk)")
        .expressionAttributeNames(Map.of("#pk", "id"))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    // 2) Put Reservation (HELD) - must not exist
    Put putReservation = Put.builder()
        .tableName(reservationTable)
        .item(reservationItemForHold(cmd, expiresAt))
        .conditionExpression("attribute_not_exists(#pk)")
        .expressionAttributeNames(Map.of("#pk", "orderId"))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    // 3) Update Inventory (decrease) - available >= qty
    Update decInventory = Update.builder()
        .tableName(inventoryTable)
        .key(Map.of("productId", s(cmd.getProductId())))
        .updateExpression("SET #avail = #avail - :q, #updatedAt = :now")
        .conditionExpression("attribute_exists(#pk) AND #avail >= :q")
        .expressionAttributeNames(Map.of(
            "#pk", "productId",
            "#avail", "available",
            "#updatedAt", "updatedAt"
        ))
        .expressionAttributeValues(Map.of(
            ":q", n(cmd.getQuantity()),
            ":now", n(now.toEpochMilli())
        ))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    TransactWriteItemsRequest req = TransactWriteItemsRequest.builder()
        .transactItems(
            TransactWriteItem.builder().put(putOrder).build(),
            TransactWriteItem.builder().put(putReservation).build(),
            TransactWriteItem.builder().update(decInventory).build()
        )
        .build();

    try {
      dynamoDb.transactWriteItems(req);
      return PrepareTxnResult.builder()
          .orderId(cmd.getOrderId())
          .idempotencyKey(cmd.getIdempotencyKey())
          .expiresAt(expiresAt)
          .duplicated(false)
          .build();
    } catch (TransactionCanceledException tce) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

//
//  @Override
//  public CreateTxnResult create(CreateTxnCommand cmd) {
//    Instant now = Instant.now(clock);
//
//    // 1) Reservation HELD -> CONSUMED (must be HELD, not expired, fields match)
//    Update consumeReservation = Update.builder()
//        .tableName(reservationTable)
//        .key(Map.of("orderId", s(cmd.orderId())))
//        .updateExpression("SET #st = :consumed, #consumedAt = :now")
//        .conditionExpression(
//            "attribute_exists(#pk) " +
//                "AND #st = :held " +
//                "AND #expiresAt > :now " +
//                "AND #productId = :pid " +
//                "AND #qty = :q " +
//                "AND #sub = :sub " +
//                "AND #idem = :idem"
//        )
//        .expressionAttributeNames(Map.of(
//            "#pk", "orderId",
//            "#st", "status",
//            "#expiresAt", "expiresAt",
//            "#productId", "productId",
//            "#qty", "quantity",
//            "#sub", "orderedSub",
//            "#idem", "idempotencyKey",
//            "#consumedAt", "consumedAt"
//        ))
//        .expressionAttributeValues(Map.of(
//            ":held", s("HELD"),
//            ":consumed", s("CONSUMED"), // 네 enum code에 맞춰 바꿔
//            ":now", n(now.toEpochMilli()),
//            ":pid", s(cmd.productId()),
//            ":q", n(cmd.quantity()),
//            ":sub", s(cmd.orderedSub()),
//            ":idem", s(cmd.idempotencyKey())
//        ))
//        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
//        .build();
//
//    // 2) Order PREPARE -> PAID (or CONFIRMED) (must be PREPARE, idem match, sub match)
//    Update markOrderPaid = Update.builder()
//        .tableName(orderTable)
//        .key(Map.of("id", s(cmd.orderId())))
//        .updateExpression("SET #st = :paid, #paidAt = :now, #updatedAt = :now")
//        .conditionExpression(
//            "attribute_exists(#pk) " +
//                "AND #st = :prepare " +
//                "AND #idem = :idem " +
//                "AND #sub = :sub"
//        )
//        .expressionAttributeNames(Map.of(
//            "#pk", "id",
//            "#st", "status",
//            "#idem", "idempotencyKey",
//            "#sub", "orderedSub",
//            "#paidAt", "paidAt",
//            "#updatedAt", "updatedAt"
//        ))
//        .expressionAttributeValues(Map.of(
//            ":prepare", s("PREPARE"),
//            ":paid", s("PAID"), // 네 OrderStatus code에 맞춰 바꿔
//            ":now", n(now.toEpochMilli()),
//            ":idem", s(cmd.idempotencyKey()),
//            ":sub", s(cmd.orderedSub())
//        ))
//        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
//        .build();
//
//    TransactWriteItemsRequest req = TransactWriteItemsRequest.builder()
//        .transactItems(
//            TransactWriteItem.builder().update(consumeReservation).build(),
//            TransactWriteItem.builder().update(markOrderPaid).build()
//        )
//        .build();
//
//    try {
//      dynamoDb.transactWriteItems(req);
//      return CreateTxnResult.success(cmd.orderId());
//    } catch (Exception e) {
//      throw TxnErrorMapper.map("CREATE_TXN_FAILED", e);
//    }
//  }
//
//  // ---------- Cancel ----------
//  @Override
//  public CancelTxnResult cancel(CancelTxnCommand cmd) {
//    Instant now = Instant.now(clock);
//
//    // 1) Order PREPARE -> CANCELLED (must be PREPARE, idem+sub match)
//    Update cancelOrder = Update.builder()
//        .tableName(orderTable)
//        .key(Map.of("id", s(cmd.orderId())))
//        .updateExpression("SET #st = :cancel, #cancelReason = :reason, #cancelledAt = :now, #updatedAt = :now")
//        .conditionExpression(
//            "attribute_exists(#pk) " +
//                "AND #st = :prepare " +
//                "AND #idem = :idem " +
//                "AND #sub = :sub"
//        )
//        .expressionAttributeNames(Map.of(
//            "#pk", "id",
//            "#st", "status",
//            "#idem", "idempotencyKey",
//            "#sub", "orderedSub",
//            "#cancelReason", "cancelReason",
//            "#cancelledAt", "cancelledAt",
//            "#updatedAt", "updatedAt"
//        ))
//        .expressionAttributeValues(Map.of(
//            ":prepare", s("PREPARE"),
//            ":cancel", s("CANCELLED"),
//            ":reason", s(cmd.cancelReason() == null ? "" : cmd.cancelReason()),
//            ":now", n(now.toEpochMilli()),
//            ":idem", s(cmd.idempotencyKey()),
//            ":sub", s(cmd.orderedSub())
//        ))
//        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
//        .build();
//
//    // 2) Reservation HELD -> RELEASED (must be HELD, fields match, not expired 선택)
//    Update releaseReservation = Update.builder()
//        .tableName(reservationTable)
//        .key(Map.of("orderId", s(cmd.orderId())))
//        .updateExpression("SET #st = :released, #releasedAt = :now")
//        .conditionExpression(
//            "attribute_exists(#pk) " +
//                "AND #st = :held " +
//                "AND #productId = :pid " +
//                "AND #qty = :q " +
//                "AND #sub = :sub " +
//                "AND #idem = :idem"
//        )
//        .expressionAttributeNames(Map.of(
//            "#pk", "orderId",
//            "#st", "status",
//            "#productId", "productId",
//            "#qty", "quantity",
//            "#sub", "orderedSub",
//            "#idem", "idempotencyKey",
//            "#releasedAt", "releasedAt"
//        ))
//        .expressionAttributeValues(Map.of(
//            ":held", s("HELD"),
//            ":released", s("RELEASED"),
//            ":now", n(now.toEpochMilli()),
//            ":pid", s(cmd.productId()),
//            ":q", n(cmd.quantity()),
//            ":sub", s(cmd.orderedSub()),
//            ":idem", s(cmd.idempotencyKey())
//        ))
//        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
//        .build();
//
//    // 3) Inventory increase (+qty) - happens only if 1 & 2 succeed (same transaction)
//    Update incInventory = Update.builder()
//        .tableName(inventoryTable)
//        .key(Map.of("productId", s(cmd.productId())))
//        .updateExpression("SET #avail = #avail + :q, #updatedAt = :now")
//        .conditionExpression("attribute_exists(#pk)")
//        .expressionAttributeNames(Map.of(
//            "#pk", "productId",
//            "#avail", "available",
//            "#updatedAt", "updatedAt"
//        ))
//        .expressionAttributeValues(Map.of(
//            ":q", n(cmd.quantity()),
//            ":now", n(now.toEpochMilli())
//        ))
//        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
//        .build();
//
//    TransactWriteItemsRequest req = TransactWriteItemsRequest.builder()
//        .transactItems(
//            TransactWriteItem.builder().update(cancelOrder).build(),
//            TransactWriteItem.builder().update(releaseReservation).build(),
//            TransactWriteItem.builder().update(incInventory).build()
//        )
//        .build();
//
//    try {
//      dynamoDb.transactWriteItems(req);
//      return CancelTxnResult.success(cmd.orderId());
//    } catch (Exception e) {
//      throw TxnErrorMapper.map("CANCEL_TXN_FAILED", e);
//    }
//  }


  /*  private final String orderId;
  private final String idempotencyKey;

  private final String productId;
  private final long quantity;
  private final String orderedSub;

  private final Duration holdTtl;
*/
  private Map<String, AttributeValue> orderItemForPrepare(PrepareTxnCommand cmd, Instant now) {
    Map<String, AttributeValue> m = new HashMap<>();
    m.put("id", s(cmd.getOrderId()));
    m.put("idempotencyKey", s(cmd.getIdempotencyKey()));
    m.put("productId", s(cmd.getProductId()));
    m.put("orderedSub", s(cmd.getOrderedSub()));
    m.put("quantity", n(cmd.getQuantity()));
    m.put("status", s("PREPARE"));
    m.put("createdAt", n(now.toEpochMilli()));
    m.put("updatedAt", n(now.toEpochMilli()));
    m.put("isDeleted", bool(false));
    return m;
  }

  private Map<String, AttributeValue> reservationItemForHold(
      PrepareTxnCommand cmd, Instant expiresAt) {
    Map<String, AttributeValue> m = new HashMap<>();
    m.put("orderId", s(cmd.getOrderId()));
    m.put("productId", s(cmd.getProductId()));
    m.put("quantity", n(cmd.getQuantity()));
    m.put("orderedSub", s(cmd.getOrderedSub()));
    m.put("idempotencyKey", s(cmd.getIdempotencyKey()));
    m.put("status", s("HELD"));
    m.put("expiresAt", n(expiresAt.toEpochMilli()));
    return m;
  }

  private static AttributeValue s(String v) { return AttributeValue.builder().s(v).build(); }
  private static AttributeValue n(long v) { return AttributeValue.builder().n(Long.toString(v)).build(); }
  private static AttributeValue n(Number v) { return AttributeValue.builder().n(v.toString()).build(); }
  private static AttributeValue bool(boolean v) { return AttributeValue.builder().bool(v).build(); }
}

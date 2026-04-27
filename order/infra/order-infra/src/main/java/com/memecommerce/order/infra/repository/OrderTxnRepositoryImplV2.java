package com.memecommerce.order.infra.repository;

import com.memecommerce.order.domain.OrderAssert;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderTerminationReason;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.constants.OrderOutboxConstants;
import com.memecommerce.order.infra.constants.OrderTxnConstants;
import com.memecommerce.order.infra.outbox.OrderOutbox;
import com.memecommerce.order.infra.outbox.OrderOutboxStatus;
import com.memecommerce.order.infra.outbox.OrderOutboxType;
import com.memecommerce.order.port.repository.OrderTxnRepositoryV2;
import com.memecommerce.order.port.usecase.general.command.RefundSyncOrderCommand;
import com.memecommerce.order.port.usecase.txn.command.CancelTxnCommand;
import com.memecommerce.order.port.usecase.txn.command.DraftPrepareCommand;
import com.memecommerce.order.port.usecase.txn.command.PrepareOutboxCommand;
import com.memecommerce.order.port.usecase.txn.command.PatchTxnCommand;
import com.memecommerce.order.port.usecase.txn.result.PatchTxnResult;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.ReturnValuesOnConditionCheckFailure;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.Update;

import static com.memecommerce.order.infra.mapper.OrderDdbAttributeReader.readBigDecimal;
import static com.memecommerce.order.infra.mapper.OrderDdbAttributeReader.readBool;
import static com.memecommerce.order.infra.mapper.OrderDdbAttributeReader.readInstantEpochMillis;
import static com.memecommerce.order.infra.mapper.OrderDdbAttributeReader.readLong;
import static com.memecommerce.order.infra.mapper.OrderDdbAttributeReader.readS;

@RequiredArgsConstructor
public class OrderTxnRepositoryImplV2 implements OrderTxnRepositoryV2 {

  private final DynamoDbClient dynamoDb;

  private final String orderTable;
  private final String orderOutboxTable;
  @Override
  public void prepareNew(DraftPrepareCommand cmd, Instant now) {

    Put put = Put.builder()
        .tableName(orderTable)
        .item(orderItemForPrepare(cmd, now))
        .conditionExpression("attribute_not_exists(#pk)")
        .expressionAttributeNames(Map.of("#pk", OrderTxnConstants.ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().put(put).build())
          .build());
    } catch (TransactionCanceledException tce) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }
  @Override
  public void prepareReuse(DraftPrepareCommand cmd, Instant now) {
    
    Update reuseUpdate = Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderTxnConstants.ID, s(cmd.getCurrentOrderId())))
        .updateExpression("SET #rn=:rn, #rp=:rp, #ra=:ra, #sm=:sm, #updatedAt=:now")
        .conditionExpression("attribute_exists(#id) AND #st=:paymentPending AND #idem=:idem")
        .expressionAttributeNames(Map.of(
            "#id", OrderTxnConstants.ID,
            "#st", OrderTxnConstants.STATUS,
            "#idem", OrderTxnConstants.IDEM,
            "#rn", OrderTxnConstants.RECIPIENT_NAME,
            "#rp", OrderTxnConstants.RECIPIENT_PHONE,
            "#ra", OrderTxnConstants.RECIPIENT_ADDRESS,
            "#sm", OrderTxnConstants.SHIPPING_MEMO,
            "#updatedAt", OrderTxnConstants.UPDATED_AT))
        .expressionAttributeValues(Map.of(
            ":paymentPending", s(OrderStatus.PAYMENT_PENDING.getCode()),
            ":idem", s(cmd.getIdempotencyKey()),
            ":rn", s(cmd.getRecipientName()),
            ":rp", s(cmd.getRecipientPhoneNumber()),
            ":ra", s(cmd.getRecipientAddress()),
            ":sm", s(cmd.getShippingMemo() == null ? "" : cmd.getShippingMemo()),
            ":now", n(now.toEpochMilli())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      dynamoDb.updateItem(r -> r.tableName(orderTable)
          .key(Map.of(OrderTxnConstants.ID, s(cmd.getCurrentOrderId())))
          .updateExpression(reuseUpdate.updateExpression())
          .conditionExpression(reuseUpdate.conditionExpression())
          .expressionAttributeNames(reuseUpdate.expressionAttributeNames())
          .expressionAttributeValues(reuseUpdate.expressionAttributeValues())
      );
    } catch (TransactionCanceledException tce) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public PatchTxnResult patch(PatchTxnCommand cmd, Instant now) {
    Map<String, String> names = new HashMap<>();
    names.put("#id", OrderTxnConstants.ID);
    names.put("#st", OrderTxnConstants.STATUS);
    names.put("#orderedSub", OrderTxnConstants.ORDERED_SUB);
    names.put("#idem", OrderTxnConstants.IDEM);
    names.put("#productId", OrderTxnConstants.PRODUCT_ID);
    names.put("#qty", OrderTxnConstants.QTY);
    names.put("#paymentKey", OrderTxnConstants.PAYMENT_KEY);
    names.put("#paymentProvider", OrderTxnConstants.PAYMENT_PROVIDER);
    names.put("#paymentMethod", OrderTxnConstants.PAYMENT_METHOD);
    names.put("#amount", OrderTxnConstants.AMOUNT);
    names.put("#currency", OrderTxnConstants.CURRENCY);
    names.put("#updatedAt", OrderTxnConstants.UPDATED_AT);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(":sub", s(cmd.getOrderedSub()));
    values.put(":idem", s(cmd.getIdempotencyKey()));
    values.put(":productId", s(cmd.getProductId()));
    values.put(":paymentPending", s(OrderStatus.PAYMENT_PENDING.getCode()));
    values.put(":prepare", s(OrderStatus.PREPARE.getCode()));
    values.put(":qty", n(cmd.getQuantity()));
    values.put(":paymentKey", s(cmd.getPaymentKey()));
    values.put(":paymentProvider", s(cmd.getPaymentProvider() == null ? "" : cmd.getPaymentProvider()));
    values.put(":paymentMethod", s(cmd.getPaymentMethod() == null ? "" : cmd.getPaymentMethod()));
    values.put(":amount", n(cmd.getAmount()));
    values.put(":currency", s(cmd.getCurrency() == null ? "" : cmd.getCurrency()));
    values.put(":now", n(now.toEpochMilli()));

    try {
      Map<String, AttributeValue> updated = dynamoDb.updateItem(r -> r
              .tableName(orderTable)
              .key(Map.of(OrderTxnConstants.ID, s(cmd.getOrderId())))
              .updateExpression(
                  "SET #qty=:qty, #paymentKey=:paymentKey, #paymentProvider=:paymentProvider, "
                      + "#paymentMethod=:paymentMethod, #amount=:amount, #currency=:currency, "
                      + "#updatedAt=:now")
              .conditionExpression(
                  "attribute_exists(#id) AND #orderedSub=:sub AND #idem=:idem "
                      + "AND #productId=:productId AND (#st=:paymentPending OR #st=:prepare)")
              .expressionAttributeNames(names)
              .expressionAttributeValues(values)
              .returnValues(ReturnValue.ALL_NEW))
          .attributes();

      return mapToPatchTxnResult(updated);
    } catch (ConditionalCheckFailedException e) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }
  @Override
  public void prepareOverwrite(DraftPrepareCommand cmd, Instant now) {
    

    Update cancelOld = Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderTxnConstants.ID, s(cmd.getPrevOrderId())))
        .updateExpression("SET #st = :cancel, #updatedAt = :now")
        .conditionExpression("attribute_exists(#id) AND #st = :paymentPending")
        .expressionAttributeNames(Map.of(
            "#id", OrderTxnConstants.ID,
            "#st", OrderTxnConstants.STATUS,
            "#updatedAt", OrderTxnConstants.UPDATED_AT))
        .expressionAttributeValues(Map.of(
            ":paymentPending", s(OrderStatus.PAYMENT_PENDING.getCode()),
            ":cancel", s(OrderStatus.CANCELLED.getCode()),
            ":now", n(now.toEpochMilli())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    Put putNew = Put.builder()
        .tableName(orderTable)
        .item(orderItemForPrepare(cmd, now))
        .conditionExpression("attribute_not_exists(#pk)")
        .expressionAttributeNames(Map.of("#pk", OrderTxnConstants.ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(
              TransactWriteItem.builder().update(cancelOld).build(),
              TransactWriteItem.builder().put(putNew).build())
          .build());
    } catch (TransactionCanceledException tce) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public Order cancel(CancelTxnCommand cmd, Instant now) {
    String outboxId = OrderOutbox.cancelOutboxId(cmd.getId());

    String orderCond =
        "attribute_exists(#id) AND #orderedSub = :sub AND (" +
            "(#st = :paymentPending AND #idem = :idem) OR " +
            "(#st = :cancelled AND #idem = :idem)" +
            ")";

    String orderUpdate =
        "SET #st = :cancelled, #cancelReason = :reason, #cancelReasonCode = :reasonCode, " +
            "#cancelledAt = :now, #updatedAt = :now";

    Update updateOrder = Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderTxnConstants.ID, s(cmd.getId())))
        .updateExpression(orderUpdate)
        .conditionExpression(orderCond)
        .expressionAttributeNames(Map.of(
            "#id", OrderTxnConstants.ID,
            "#orderedSub", OrderTxnConstants.ORDERED_SUB,
            "#st", OrderTxnConstants.STATUS,
            "#idem", OrderTxnConstants.IDEM,
            "#updatedAt", OrderTxnConstants.UPDATED_AT,
            "#cancelledAt", OrderTxnConstants.CANCELLED_AT,
            "#cancelReason", OrderTxnConstants.CANCEL_REASON,
            "#cancelReasonCode", OrderTxnConstants.CANCEL_REASON_CODE
        ))
        .expressionAttributeValues(Map.of(
            ":sub", s(cmd.getOrderedSub()),
            ":paymentPending", s(OrderStatus.PAYMENT_PENDING.getCode()),
            ":cancelled", s(OrderStatus.CANCELLED.getCode()),
            ":idem", s(cmd.getIdempotencyKey()),
            ":reason", s(cmd.getReason()),
            ":reasonCode", s(cmd.getReasonCode() == null ? "" : cmd.getReasonCode()),
            ":now", n(now.toEpochMilli())
        ))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    Put putOutbox = Put.builder()
        .tableName(orderOutboxTable)
        .item(outboxItemForCancel(cmd, outboxId, now))
        .conditionExpression("attribute_not_exists(#pk)")
        .expressionAttributeNames(Map.of("#pk",
            OrderOutboxConstants.OUTBOX_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(
              TransactWriteItem.builder().update(updateOrder).build(),
              TransactWriteItem.builder().put(putOutbox).build()
          )
          .build());

      Map<String, AttributeValue> item = dynamoDb.getItem(g -> g
              .tableName(orderTable)
              .key(Map.of(OrderTxnConstants.ID, s(cmd.getId()))))
          .item();

      return mapToOrder(item);

    } catch (TransactionCanceledException tce) {

      Map<String, AttributeValue> orderItem = dynamoDb.getItem(g -> g
              .tableName(orderTable)
              .key(Map.of(OrderTxnConstants.ID, s(cmd.getId())))
              .projectionExpression("#st, #sub, #idem")
              .expressionAttributeNames(Map.of(
                  "#st", OrderTxnConstants.STATUS,
                  "#sub", OrderTxnConstants.ORDERED_SUB,
                  "#idem", OrderTxnConstants.IDEM
              )))
          .item();

      if (orderItem == null || orderItem.isEmpty()) {
        throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
      }

      String storedSub = getS(orderItem.get(OrderTxnConstants.ORDERED_SUB));
      String storedStatus = getS(orderItem.get(OrderTxnConstants.STATUS));
      String storedIdem = getS(orderItem.get(OrderTxnConstants.IDEM));

      if (storedSub != null && !storedSub.equals(cmd.getOrderedSub())) {
        throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDERED_SUB);
      }

      if (!"PAYMENT_PENDING".equals(storedStatus) && !"CANCELLED".equals(storedStatus)) {
        throw new OrderCustomException(OrderExceptionCode.NOT_CANCELLABLE_STATUS);
      }

      if (storedIdem != null && !storedIdem.equals(cmd.getIdempotencyKey())) {
        throw new OrderCustomException(OrderExceptionCode.CONFLICT);
      }

      Map<String, AttributeValue> outboxItem = dynamoDb.getItem(g -> g
              .tableName(orderOutboxTable)
              .key(Map.of(
                  OrderOutboxConstants.OUTBOX_ID, s(outboxId)
              )))
          .item();

      if (outboxItem != null && !outboxItem.isEmpty()) {
        Map<String, AttributeValue> fullOrder = dynamoDb.getItem(g -> g
                .tableName(orderTable)
                .key(Map.of(OrderTxnConstants.ID, s(cmd.getId()))))
            .item();
        return mapToOrder(fullOrder);
      }

      throw new OrderCustomException(OrderExceptionCode.CONFLICT);

    } catch (Exception ex) {
      throw ex;
    }
  }

  private Map<String, AttributeValue> orderItemForPrepare(DraftPrepareCommand cmd, Instant now) {
    Map<String, AttributeValue> m = new HashMap<>();
    m.put(OrderTxnConstants.ID, s(cmd.getCurrentOrderId()));
    m.put(OrderTxnConstants.IDEM, s(cmd.getIdempotencyKey()));
    m.put(OrderTxnConstants.STATUS, s(OrderStatus.PAYMENT_PENDING.getCode()));

    m.put(OrderTxnConstants.PRODUCT_ID, s(cmd.getProductId()));
    m.put(OrderTxnConstants.ORDERED_SUB, s(cmd.getOrderedSub()));
    m.put(OrderTxnConstants.QTY, n(cmd.getQuantity()));

    m.put(OrderTxnConstants.RECIPIENT_NAME, s(cmd.getRecipientName()));
    m.put(OrderTxnConstants.RECIPIENT_PHONE, s(cmd.getRecipientPhoneNumber()));
    m.put(OrderTxnConstants.RECIPIENT_ADDRESS, s(cmd.getRecipientAddress()));
    m.put(OrderTxnConstants.SHIPPING_MEMO, s(cmd.getShippingMemo() == null ? "" : cmd.getShippingMemo()));

    m.put(OrderTxnConstants.CREATED_AT, n(now.toEpochMilli()));
    m.put(OrderTxnConstants.UPDATED_AT, n(now.toEpochMilli()));
    m.put(OrderTxnConstants.IS_DELETED, AttributeValue.builder().bool(false).build());
    return m;
  }

  private Map<String, AttributeValue> outboxItemForCancel(
      CancelTxnCommand cmd, String outboxId, Instant now) {

    Map<String, AttributeValue> m = new HashMap<>();

    m.put(OrderOutboxConstants.OUTBOX_ID, s(outboxId));
    m.put(OrderOutboxConstants.ORDER_ID, s(cmd.getId()));
    m.put(OrderOutboxConstants.PRODUCT_ID, s(cmd.getProductId()));
    m.put(OrderOutboxConstants.QTY, n(cmd.getQuantity()));
    m.put(OrderOutboxConstants.ORDERED_SUB, s(cmd.getOrderedSub()));

    m.put(OrderOutboxConstants.TYPE, s(OrderOutboxConstants.TYPE_INVENTORY_RELEASE));
    m.put(OrderOutboxConstants.STATUS, s(OrderOutboxConstants.STATUS_PENDING));

    m.put(OrderOutboxConstants.PAYLOAD, s(""));
    m.put(OrderOutboxConstants.CREATED_AT, n(now.toEpochMilli()));
    m.put(OrderOutboxConstants.UPDATED_AT, n(now.toEpochMilli()));
    m.put(OrderOutboxConstants.LAST_ERROR, s(""));

    return m;
  }

  @Override
  public void putPrepareOutboxRequested(PrepareOutboxCommand c, Instant now) {
    

    Put put = Put.builder()
        .tableName(orderOutboxTable)
        .item(prepareOutboxItem(c, now))
        .conditionExpression("attribute_not_exists(#id)")
        .expressionAttributeNames(Map.of("#id", "id"))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().put(put).build())
          .build());
    } catch (TransactionCanceledException tce) {
    }
  }

  @Override
  public void markOutboxPublished(String outboxId, Instant now) {
    Update upd = Update.builder()
        .tableName(orderOutboxTable)
        .key(Map.of("id", s(outboxId)))
        .updateExpression("SET #st=:published, #updatedAt=:now")
        .conditionExpression("attribute_exists(#id) AND #st=:pending")
        .expressionAttributeNames(Map.of("#id", "id", "#st", "status", "#updatedAt", "updatedAt"))
        .expressionAttributeValues(Map.of(
            ":pending", s(OrderOutboxConstants.STATUS_PENDING),
            ":published", s(OrderOutboxConstants.STATUS_PUBLISHED),
            ":now", n(now.toEpochMilli())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().update(upd).build())
          .build());
    } catch (TransactionCanceledException ignore) {
    }
  }

  @Override
  public void markOutboxProcessing(String outboxId, Instant now) {
    

    Update upd = Update.builder()
        .tableName(orderOutboxTable)
        .key(Map.of("id", s(outboxId)))
        .updateExpression("SET #st=:proc, #updatedAt=:now")
        .conditionExpression("attribute_exists(#id) AND #st=:pending")
        .expressionAttributeNames(Map.of("#id", "id", "#st", "status", "#updatedAt", "updatedAt"))
        .expressionAttributeValues(Map.of(
            ":pending", s(OrderOutboxConstants.STATUS_PENDING),
            ":proc", s(OrderOutboxConstants.STATUS_PROCESSING),
            ":now", n(now.toEpochMilli())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().update(upd).build())
          .build());
    } catch (TransactionCanceledException ignore) {
    }
  }

  @Override
  public void markOutboxDone(String outboxId, Instant now) {
    Update upd = Update.builder()
        .tableName(orderOutboxTable)
        .key(Map.of("id", s(outboxId)))
        .updateExpression("SET #st=:done, #updatedAt=:now")
        .conditionExpression("attribute_exists(#id) AND (#st=:proc OR #st=:pending OR #st=:published)")
        .expressionAttributeNames(Map.of("#id", "id", "#st", "status", "#updatedAt", "updatedAt"))
        .expressionAttributeValues(Map.of(
            ":pending", s(OrderOutboxStatus.PENDING.getCode()),
            ":published", s(OrderOutboxStatus.PUBLISHED.getCode()),
            ":proc", s(OrderOutboxStatus.PROCESSING.getCode()),
            ":done", s(OrderOutboxStatus.DONE.getCode()),
            ":now", n(now.toEpochMilli())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().update(upd).build())
          .build());
    } catch (TransactionCanceledException ignore) {
      // already completed or handled by another consumer
    }
  }

  @Override
  public void markOutboxDone(String orderId, String refundIdemKey, String outboxId, Instant now) {
    
    Update updOrder = Update.builder()
        .tableName(orderTable)
        .key(Map.of("id", s(orderId)))
        .updateExpression("SET #st=:refunded, #updatedAt=:now")
        .conditionExpression("attribute_exists(#id) AND (#st=:refunding) AND (#idem = :idem)")
        .expressionAttributeNames(
            Map.of(
                "#id", "id",
                "#st", "status",
                "#updatedAt", "updatedAt",
                "#idem", "idempotencyKey"))
        .expressionAttributeValues(Map.of(
            ":refunding", s(OrderStatus.REFUNDING.getCode()),
            ":refunded", s(OrderStatus.REFUNDED.getCode()),
            ":idem", s(refundIdemKey),
            ":now", n(now.toEpochMilli())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    Update updOutbox = Update.builder()
        .tableName(orderOutboxTable)
        .key(Map.of("id", s(outboxId)))
        .updateExpression("SET #st=:done, #updatedAt=:now")
        .conditionExpression("attribute_exists(#id) AND (#st=:proc OR #st=:pending)")
        .expressionAttributeNames(Map.of("#id", "id", "#st", "status", "#updatedAt", "updatedAt"))
        .expressionAttributeValues(Map.of(
            ":pending", s(OrderOutboxStatus.PENDING.getCode()),
            ":proc", s(OrderOutboxStatus.PROCESSING.getCode()),
            ":done", s(OrderOutboxStatus.DONE.getCode()),
            ":now", n(now.toEpochMilli())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          // .returnCancellationReasons(true)
          .transactItems(
              TransactWriteItem.builder().update(updOrder).build(),
              TransactWriteItem.builder().update(updOutbox).build())
          .build());
      return;

    } catch (TransactionCanceledException tce) {
      //   0) updOrder
      //   1) updOutbox

      boolean orderCondFailed = false;
      boolean outboxCondFailed = false;

      Map<String, AttributeValue> oldOrder = null;
      Map<String, AttributeValue> oldOutbox = null;

      var reasons = tce.cancellationReasons();
      if (reasons != null && reasons.size() >= 2) {
        var r0 = reasons.get(0);
        var r1 = reasons.get(1);

        if (r0 != null && "ConditionalCheckFailed".equals(r0.code())) {
          orderCondFailed = true;
          oldOrder = r0.item();
        }
        if (r1 != null && "ConditionalCheckFailed".equals(r1.code())) {
          outboxCondFailed = true;
          oldOutbox = r1.item();
        }

        if ((r0 != null && r0.code() != null && !"ConditionalCheckFailed".equals(r0.code()))
            || (r1 != null && r1.code() != null && !"ConditionalCheckFailed".equals(r1.code()))) {
          throw tce;
        }
      } else {
        throw tce;
      }

      if (oldOrder == null) {
        oldOrder = dynamoDb.getItem(b -> b
            .tableName(orderTable)
            .key(Map.of("id", s(orderId)))
            .projectionExpression("#st, #idem")
            .expressionAttributeNames(Map.of(
                "#st", "status",
                "#idem", "idempotencyKey"))
            .consistentRead(true)
        ).item();
      }

      if (oldOrder == null || oldOrder.isEmpty()) {
        throw tce;
      }

      String st = getS(oldOrder, "status");
      String idem = getS(oldOrder, "idempotencyKey");

      boolean orderAlreadyRefunded =
          OrderStatus.REFUNDED.getCode().equals(st) && refundIdemKey.equals(idem);

      if (oldOutbox == null) {
        oldOutbox = dynamoDb.getItem(b -> b
            .tableName(orderOutboxTable)
            .key(Map.of("id", s(outboxId)))
            .projectionExpression("#st")
            .expressionAttributeNames(Map.of("#st", "status"))
            .consistentRead(true)
        ).item();
      }

      boolean outboxAlreadyDone = false;
      if (oldOutbox != null && !oldOutbox.isEmpty()) {
        String outboxSt = getS(oldOutbox, "status");
        outboxAlreadyDone = OrderOutboxStatus.DONE.getCode().equals(outboxSt);
      }

      if ((orderCondFailed && orderAlreadyRefunded) || (outboxCondFailed && outboxAlreadyDone)) {
        return;
      }

      if (orderCondFailed) {
        if (!refundIdemKey.equals(idem)) {
          throw new OrderCustomException(OrderExceptionCode.CONFLICT);
        }
        throw new OrderCustomException(OrderExceptionCode.NOT_ALLOWED_TO_REFUND_STATUS);
      }

      if (outboxCondFailed && !outboxAlreadyDone) {
        throw new OrderCustomException(OrderExceptionCode.CONFLICT);
      }

      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public void markOutboxFailed(String outboxId, String lastError, Instant now) {
    

    Update upd = Update.builder()
        .tableName(orderOutboxTable)
        .key(Map.of("id", s(outboxId)))
        .updateExpression("SET #st=:failed, #lastError=:err, #updatedAt=:now")
        .conditionExpression("attribute_exists(#id)")
        .expressionAttributeNames(Map.of(
            "#id", "id",
            "#st", "status",
            "#lastError", "lastError",
            "#updatedAt", "updatedAt"))
        .expressionAttributeValues(Map.of(
            ":failed", s("FAILED"),
            ":err", s(lastError == null ? "" : lastError),
            ":now", n(now.toEpochMilli())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().update(upd).build())
          .build());
    } catch (TransactionCanceledException ignore) {
    }
  }

  @Override
  public boolean tryMarkOutboxProcessing(String outboxId, Instant now) {
    

    try {
      dynamoDb.updateItem(r -> r
          .tableName(orderOutboxTable)
          .key(Map.of(OrderOutboxConstants.OUTBOX_ID, s(outboxId))) // "id"
          .updateExpression("SET #st=:proc, #updatedAt=:now")
          .conditionExpression(
              "attribute_exists(#id) AND (#st=:published OR #st=:pending OR #st=:failed)")
          .expressionAttributeNames(Map.of(
              "#id", OrderOutboxConstants.OUTBOX_ID,
              "#st", OrderOutboxConstants.STATUS,
              "#updatedAt", OrderOutboxConstants.UPDATED_AT
          ))
          .expressionAttributeValues(Map.of(
              ":pending", s(OrderOutboxConstants.STATUS_PENDING),
              ":published", s(OrderOutboxConstants.STATUS_PUBLISHED),
              ":failed", s(OrderOutboxConstants.STATUS_FAILED),
              ":proc", s(OrderOutboxConstants.STATUS_PROCESSING),
              ":now", n(now.toEpochMilli())
          ))
      );
      return true;
    } catch (ConditionalCheckFailedException e) {
      return false;
    }
  }

  @Override
  public void refundSync(RefundSyncOrderCommand cmd, Instant now) {
    
    validRefundPrefix(cmd.getIdempotencyKey());
    final String outboxId = generateOutboxId(
        OrderOutboxType.TYPE_REFUND_REQUESTED.getCode(), cmd.getOrderId());
    final String outboxPending = OrderOutboxStatus.PENDING.getCode();

    Update updateOrder = Update.builder()
        .tableName(orderTable)
        .key(Map.of("id", s(cmd.getOrderId())))
        .updateExpression(
            "SET #status = :refunding, #cancelCode = :cancelCode, "
                + "#cancelledAt = :now, #updatedAt = :now, "
                + "#idem = :idem")
        .conditionExpression(
            "attribute_exists(#id) AND (#status = :shipping OR #status = :paid)")
        .expressionAttributeNames(Map.of(
            "#id", "id",
            "#status", "status",
            "#cancelledAt", "cancelledAt",
            "#cancelCode", "cancelCode",
            "#updatedAt", "updatedAt",
            "#idem", "idempotencyKey"))
        .expressionAttributeValues(Map.of(
            ":refunding", s(OrderStatus.REFUNDING.getCode()),
            ":shipping", s(OrderStatus.SHIPPING.getCode()),
            ":paid", s(OrderStatus.PAID.getCode()),
            ":cancelCode", s(cmd.getReasonCode()),
            ":now", n(now.toEpochMilli()),
            ":idem", s(cmd.getIdempotencyKey())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    Put putOrderOutbox = Put.builder()
        .tableName(orderOutboxTable)
        .item(Map.of(
            "id", s(outboxId),
            "orderId", s(cmd.getOrderId()),
            "idempotencyKey", s(cmd.getIdempotencyKey()),
            "productId", s(cmd.getProductId()),
            "orderedSub", s(cmd.getSub()),
            "type", s(OrderOutboxType.TYPE_REFUND_REQUESTED.getCode()),
            "status", s(outboxPending),
            "retryCount", n(0),
            "createdAt", n(now.toEpochMilli()),
            "updatedAt", n(now.toEpochMilli())
        ))
        .conditionExpression("attribute_not_exists(#id)")
        .expressionAttributeNames(Map.of("#id", "id"))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      dynamoDb.transactWriteItems(
          TransactWriteItemsRequest.builder()
              // .returnCancellationReasons(true)
              .transactItems(
                  TransactWriteItem.builder().update(updateOrder).build(),
                  TransactWriteItem.builder().put(putOrderOutbox).build()
              )
              .build()
      );
      return;

    } catch (TransactionCanceledException tce) {
      //   1) updateOrder
      //   2) putOrderOutbox
      //

      boolean outboxAlreadyExists = false;
      boolean orderConditionFailed = false;
      Map<String, AttributeValue> oldOrder = null;

      var reasons = tce.cancellationReasons();
      if (reasons != null && reasons.size() >= 2) {
        var r0 = reasons.get(0); // order update
        var r1 = reasons.get(1); // outbox put

        if ("ConditionalCheckFailed".equals(r0.code())) {
          orderConditionFailed = true;
          oldOrder = r0.item();
        }

        if ("ConditionalCheckFailed".equals(r1.code())) {
          outboxAlreadyExists = true;
        }
      }

      if (outboxAlreadyExists) {
        if (oldOrder == null) {
          oldOrder = dynamoDb.getItem(b -> b
              .tableName(orderTable)
              .key(Map.of("id", s(cmd.getOrderId())))
              .consistentRead(true)
          ).item();
        }
        String status = getS(oldOrder, "status");
        if ((OrderStatus.REFUNDING.getCode().equals(status)
            || OrderStatus.REFUNDED.getCode().equals(status))
            && !cmd.getIdempotencyKey().equals(getS(oldOrder, "idempotencyKey"))) {
          throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_IDEMPOTENCY_KEY);
        }
        if (OrderStatus.REFUNDING.getCode().equals(status)
            || OrderStatus.REFUNDED.getCode().equals(status)) {
          return;
        }
        throw tce;
      }

      if (orderConditionFailed) {
        if (oldOrder == null) {
          oldOrder = dynamoDb.getItem(b -> b
              .tableName(orderTable)
              .key(Map.of("id", s(cmd.getOrderId())))
              .consistentRead(true)
          ).item();
        }

        if (oldOrder == null || oldOrder.isEmpty())
          throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);

        String status = getS(oldOrder, "status");
        if (OrderStatus.REFUNDING.getCode().equals(status)
            || OrderStatus.REFUNDED.getCode().equals(status)) {
          assertSameRefundIdempotencyKey(oldOrder, cmd);
          return;
        }

        throw new OrderCustomException(OrderExceptionCode.NOT_ALLOWED_TO_REFUND_STATUS);
      }

      throw tce;
    }
  }

  private static void assertSameRefundIdempotencyKey(
      Map<String, AttributeValue> oldOrder, RefundSyncOrderCommand cmd) {
    String idempotencyKey = getS(oldOrder, "idempotencyKey");
    if (!cmd.getIdempotencyKey().equals(idempotencyKey)) {
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_IDEMPOTENCY_KEY);
    }
  }

  private static String getS(Map<String, AttributeValue> item, String key) {
    if (item == null) return null;
    AttributeValue v = item.get(key);
    return v == null ? null : v.s();
  }

  private Map<String, AttributeValue> prepareOutboxItem(
      PrepareOutboxCommand c, Instant now) {
    Map<String, AttributeValue> m = new HashMap<>();
    m.put("id", s(c.getOutboxId()));
    m.put("orderId", s(c.getOrderId()));
    m.put("type", s(c.getType()));             // ?? "PREPARE_COMPENSATE"
    m.put("status", s("PENDING"));
    m.put("payload", s(c.getPayloadJson()));
    m.put("createdAt", n(now.toEpochMilli()));
    m.put("updatedAt", n(now.toEpochMilli()));
    m.put("lastError", s(""));
    return m;
  }
  private static AttributeValue s(String v) { return AttributeValue.builder().s(v).build(); }
  private static AttributeValue n(long v) { return AttributeValue.builder().n(Long.toString(v)).build(); }
  private static String getS(AttributeValue av) {
    return av == null ? null : av.s();
  }
  private PatchTxnResult mapToPatchTxnResult(Map<String, AttributeValue> attrs) {
    if (attrs == null || attrs.isEmpty()) {
      throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
    }

    return PatchTxnResult.of(
        readS(attrs, OrderTxnConstants.ID),
        readS(attrs, OrderTxnConstants.IDEM),
        readS(attrs, OrderTxnConstants.PRODUCT_ID),
        readLong(attrs, OrderTxnConstants.QTY),
        readS(attrs, OrderTxnConstants.STATUS));
  }

  private Order mapToOrder(Map<String, AttributeValue> attrs) {
    if (attrs == null || attrs.isEmpty()) return null;

    String cancelReasonCode = readS(attrs, OrderTxnConstants.CANCEL_REASON);
    if (cancelReasonCode == null) cancelReasonCode = readS(attrs, OrderTxnConstants.CANCEL_REASON_CODE);

    return Order.Builder.builder()
        .id(readS(attrs, OrderTxnConstants.ID))
        .productId(readS(attrs, OrderTxnConstants.PRODUCT_ID))
        .quantity(readLong(attrs, OrderTxnConstants.QTY))
        .status(OrderStatus.from(readS(attrs,OrderTxnConstants.STATUS)))

        .orderedSub(readS(attrs, OrderTxnConstants.ORDERED_SUB))
        .idempotencyKey(readS(attrs, OrderTxnConstants.IDEM))

        .recipientName(readS(attrs, OrderTxnConstants.RECIPIENT_NAME))
        .recipientPhoneNumber(readS(attrs, OrderTxnConstants.RECIPIENT_PHONE))
        .recipientAddress(readS(attrs, OrderTxnConstants.RECIPIENT_ADDRESS))
        .shippingMemo(readS(attrs, OrderTxnConstants.SHIPPING_MEMO))

        .createdAt(readInstantEpochMillis(attrs, OrderTxnConstants.CREATED_AT))
        .updatedAt(readInstantEpochMillis(attrs, OrderTxnConstants.UPDATED_AT))

        .cancelledAt(readInstantEpochMillis(attrs, OrderTxnConstants.CANCELLED_AT))
        .cancelReason(OrderTerminationReason.fromCode(cancelReasonCode))
        .isDeleted(readBool(attrs, OrderTxnConstants.IS_DELETED))

        .price(readBigDecimal(attrs, "price"))
        .totalPrice(readBigDecimal(attrs, "totalPrice"))
        .paidAt(readInstantEpochMillis(attrs, "paidAt"))
        .ver(readLong(attrs, "ver"))

        .productOwnerSub(readS(attrs, "productOwnerSub"))
        .productOwnerNickname(readS(attrs, "productOwnerNickname"))
        .productCoverImageKey(readS(attrs, "productCoverImageKey"))
        .productName(readS(attrs, "productName"))
        .productDescription(readS(attrs, "productDescription"))

        .paymentKey(readS(attrs, "paymentKey"))
        .paymentProvider(readS(attrs, "paymentProvider"))
        .paymentMethod(readS(attrs, "paymentMethod"))

        .build();
  }

  private RuntimeException classifyCancelFailure(CancelTxnCommand cmd) {
    Map<String, AttributeValue> item = dynamoDb.getItem(g -> g
            .tableName(orderTable)
            .key(Map.of(OrderTxnConstants.ID, s(cmd.getId())))
            .projectionExpression("#st, #sub, #idem")
            .expressionAttributeNames(Map.of(
                "#st", OrderTxnConstants.STATUS,
                "#sub", OrderTxnConstants.ORDERED_SUB,
                "#idem", OrderTxnConstants.IDEM
            )))
        .item();

    if (item == null || item.isEmpty())
      return new OrderCustomException(OrderExceptionCode.NOT_FOUND);

    String storedSub = getS(item.get(OrderTxnConstants.ORDERED_SUB));
    String storedStatus = getS(item.get(OrderTxnConstants.STATUS));
    String storedIdem = getS(item.get(OrderTxnConstants.IDEM));

    if (storedSub != null && !storedSub.equals(cmd.getOrderedSub()))
      return new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDERED_SUB);

    if (!"PREPARE".equals(storedStatus) && !"CANCELLED".equals(storedStatus))
      return new OrderCustomException(OrderExceptionCode.NOT_CANCELLABLE_STATUS);

    if (storedIdem != null && !storedIdem.equals(cmd.getIdempotencyKey()))
      return new OrderCustomException(OrderExceptionCode.CONFLICT);

    return new OrderCustomException(OrderExceptionCode.CONFLICT);
  }

  private String generateOutboxId(String status, String id){
    return status + "#" + id;
  }

  private void validRefundPrefix(String idemKey){
    OrderAssert.assertRefundingIdempotencyKey(idemKey);
  }
}
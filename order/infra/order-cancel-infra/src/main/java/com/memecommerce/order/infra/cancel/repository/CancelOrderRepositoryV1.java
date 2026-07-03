package com.memecommerce.order.infra.cancel.repository;

import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.getS;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.s;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.cancel.mapper.CancelOrderItemMapper;
import com.memecommerce.order.infra.cancel.mapper.CancelOrderRequestMapper;
import com.memecommerce.order.infra.cancel.validator.CancelOrderValidator;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.outbox.OrderOutbox;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.port.cancel.usecase.command.CancelTxnCommand;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.Update;

public class CancelOrderRepositoryV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String orderTable;
  private final String orderOutboxTable;
  private final CancelOrderValidator validator;

  public CancelOrderRepositoryV1(
      DynamoDbClient dynamoDbClient, String orderTable,
      String orderOutboxTable, CancelOrderValidator validator) {
    this.dynamoDbClient = dynamoDbClient;
    this.orderTable = orderTable;
    this.orderOutboxTable = orderOutboxTable;
    this.validator = validator;
  }

  public Order cancel(CancelTxnCommand cmd, Instant now) {
    validator.validateCancel(cmd, now);

    String outboxId = OrderOutbox.cancelOutboxId(cmd.getId());

    Update updateOrder = CancelOrderRequestMapper.buildCancelOrderUpdate(orderTable, cmd, now);
    Put putOutbox = CancelOrderRequestMapper.buildCancelOutboxPut(
        orderOutboxTable, cmd, outboxId, now);

    try {
      dynamoDbClient.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(
              TransactWriteItem.builder().update(updateOrder).build(),
              TransactWriteItem.builder().put(putOutbox).build())
          .build());

      Map<String, AttributeValue> item = dynamoDbClient.getItem(g -> g
              .tableName(orderTable)
              .key(Map.of(OrderDdbSchema.FIELD_ID, s(cmd.getId()))))
          .item();

      return CancelOrderItemMapper.toOrder(item);

    } catch (TransactionCanceledException tce) {
      Map<String, AttributeValue> orderItem = dynamoDbClient.getItem(g -> g
              .tableName(orderTable)
              .key(Map.of(OrderDdbSchema.FIELD_ID, s(cmd.getId())))
              .projectionExpression(OrderDdbExpressions.PROJECTION_STATUS_SUB_IDEMPOTENCY_KEY)
              .expressionAttributeNames(Map.of(
                  OrderDdbTokens.NAME_ST, OrderDdbSchema.FIELD_STATUS,
                  OrderDdbTokens.NAME_SUB, OrderDdbSchema.FIELD_ORDERED_SUB,
                  OrderDdbTokens.NAME_IDEMPOTENCY_KEY, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY)))
          .item();

      if (orderItem == null || orderItem.isEmpty()) {
        throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
      }

      String storedSub = getS(orderItem.get(OrderDdbSchema.FIELD_ORDERED_SUB));
      String storedStatus = getS(orderItem.get(OrderDdbSchema.FIELD_STATUS));
      String storedIdem = getS(orderItem.get(OrderDdbSchema.FIELD_IDEMPOTENCY_KEY));

      if (storedSub != null && !storedSub.equals(cmd.getOrderedSub())) {
        throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDERED_SUB);
      }

      if (!OrderStatus.PAYMENT_PENDING.getCode().equals(storedStatus)
          && !OrderStatus.CANCELLED.getCode().equals(storedStatus)) {
        throw new OrderCustomException(OrderExceptionCode.NOT_CANCELLABLE_STATUS);
      }

      if (storedIdem != null && !storedIdem.equals(cmd.getIdempotencyKey())) {
        throw new OrderCustomException(OrderExceptionCode.CONFLICT);
      }

      Map<String, AttributeValue> outboxItem = dynamoDbClient.getItem(g -> g
              .tableName(orderOutboxTable)
              .key(Map.of(OrderDdbSchema.OUTBOX_FIELD_ID, s(outboxId))))
          .item();

      if (outboxItem != null && !outboxItem.isEmpty()) {
        Map<String, AttributeValue> fullOrder = dynamoDbClient.getItem(g -> g
                .tableName(orderTable)
                .key(Map.of(OrderDdbSchema.FIELD_ID, s(cmd.getId()))))
            .item();
        return CancelOrderItemMapper.toOrder(fullOrder);
      }

      throw new OrderCustomException(OrderExceptionCode.CONFLICT);

    }
  }
}

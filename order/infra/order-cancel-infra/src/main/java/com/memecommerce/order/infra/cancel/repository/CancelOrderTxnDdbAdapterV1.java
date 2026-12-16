package com.memecommerce.order.infra.cancel.repository;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.cancel.mapper.CancelOrderItemMapper;
import com.memecommerce.order.infra.cancel.mapper.CancelOrderTxnDdbRequestMapper;
import com.memecommerce.order.infra.cancel.validator.CancelOrderValidator;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.outbox.OrderOutbox;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.port.cancel.usecase.command.CancelTxnCommand;
import com.memecommerce.order.port.service.OrderLineServiceV1;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.Update;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.getS;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.s;

public class CancelOrderTxnDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String orderTable;
  private final String orderOutboxTable;
  private final CancelOrderValidator validator;
  private final OrderLineServiceV1 lineService;

  public CancelOrderTxnDdbAdapterV1(
      DynamoDbClient dynamoDbClient,
      String orderTable,
      String orderOutboxTable,
      CancelOrderValidator validator, OrderLineServiceV1 lineService) {
    this.dynamoDbClient = dynamoDbClient;
    this.orderTable = orderTable;
    this.orderOutboxTable = orderOutboxTable;
    this.validator = validator;
    this.lineService = lineService;
  }

  public Order cancelLines(String id, Instant now) {
    return lineService.cancel(id, now);
  }

  public Order cancel(CancelTxnCommand cmd, Instant now) {
    validator.validateCancel(cmd, now);

    String outboxId = OrderOutbox.cancelOutboxId(cmd.getId());

    Update updateOrder = CancelOrderTxnDdbRequestMapper.buildCancelOrderUpdate(orderTable, cmd, now);
    Put putOutbox =
        CancelOrderTxnDdbRequestMapper.buildCancelOutboxPut(orderOutboxTable, cmd, outboxId, now);

    try {
      dynamoDbClient.transactWriteItems(
          CancelOrderTxnDdbRequestMapper.buildCancelTransactWriteItems(updateOrder, putOutbox));

      Map<String, AttributeValue> item =
          dynamoDbClient
              .getItem(
                  g -> g.tableName(orderTable).key(Map.of(OrderDdbSchema.FIELD_ID, s(cmd.getId()))))
              .item();

      return CancelOrderItemMapper.toOrder(item);

    } catch (TransactionCanceledException tce) {
      Map<String, AttributeValue> orderItem =
          dynamoDbClient
              .getItem(
                  g ->
                      g.tableName(orderTable)
                          .key(Map.of(OrderDdbSchema.FIELD_ID, s(cmd.getId())))
                          .projectionExpression(
                              OrderDdbExpressions.PROJECTION_STATUS_SUB_IDEMPOTENCY_KEY)
                          .expressionAttributeNames(
                              Map.of(
                                  OrderDdbTokens.NAME_ST, OrderDdbSchema.FIELD_STATUS,
                                  OrderDdbTokens.NAME_SUB, OrderDdbSchema.FIELD_ORDERED_SUB,
                                  OrderDdbTokens.NAME_IDEMPOTENCY_KEY,
                                      OrderDdbSchema.FIELD_IDEMPOTENCY_KEY)))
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

      Map<String, AttributeValue> outboxItem =
          dynamoDbClient
              .getItem(
                  g ->
                      g.tableName(orderOutboxTable)
                          .key(Map.of(OrderDdbSchema.OUTBOX_FIELD_ID, s(outboxId))))
              .item();

      if (outboxItem != null && !outboxItem.isEmpty()) {
        Map<String, AttributeValue> fullOrder =
            dynamoDbClient
                .getItem(
                    g ->
                        g.tableName(orderTable)
                            .key(Map.of(OrderDdbSchema.FIELD_ID, s(cmd.getId()))))
                .item();
        return CancelOrderItemMapper.toOrder(fullOrder);
      }

      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }
}

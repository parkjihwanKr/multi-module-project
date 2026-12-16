package com.memecommerce.order.infra.delivery.repository;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.mapper.OrderItemMapper;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.infra.delivery.mapper.CompleteProductOrderDdbRequestMapper;
import com.memecommerce.order.infra.delivery.validator.CompleteProductOrderValidator;
import com.memecommerce.order.port.delivery.usecase.command.CompleteProductOrderCommand;
import com.memecommerce.order.port.delivery.usecase.result.CompleteProductOrderResult;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

public class CompleteProductOrderDdbAdapterV1 {
  private static final String OUTBOX_TYPE = OrderDdbSchema.OUTBOX_TYPE_COMPLETED;

  private final DynamoDbClient dynamoDbClient;
  private final String orderTable;
  private final String outboxTable;
  private final CompleteProductOrderValidator validator;

  public CompleteProductOrderDdbAdapterV1(
      DynamoDbClient dynamoDbClient,
      String orderTable,
      String outboxTable,
      CompleteProductOrderValidator validator) {
    this.dynamoDbClient = dynamoDbClient;
    this.orderTable = orderTable;
    this.outboxTable = outboxTable;
    this.validator = validator;
  }

  public CompleteProductOrderResult complete(
      CompleteProductOrderCommand command, Instant completedAt) {
    validator.validate(command, completedAt);

    Order before = getById(command.getOrderId());
    if (!before.isPhysicalProductOrder()) throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    if (isCompletedBy(command, before)) {
      return result(before);
    }

    try {
      dynamoDbClient.transactWriteItems(
          CompleteProductOrderDdbRequestMapper.buildCompleteTransactWriteItems(
              this.orderTable,
              command,
              completedAt,
              this.outboxTable,
              before));
    } catch (TransactionCanceledException exception) {
      Order current = getById(command.getOrderId());
      if (isCompletedBy(command, current)) {
        return result(current);
      }
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }

    return result(getById(command.getOrderId()));
  }

  private static boolean isCompletedBy(CompleteProductOrderCommand command, Order order) {
    return order.getStatus() == OrderStatus.COMPLETED
        && command.getIdempotencyKey().equals(order.getIdempotencyKey());
  }

  private static CompleteProductOrderResult result(Order order) {
    return new CompleteProductOrderResult(order.getId(), order.getStatus().getCode());
  }

  private Order getById(String orderId) {
    Map<String, AttributeValue> item =
        dynamoDbClient
            .getItem(
                CompleteProductOrderDdbRequestMapper.buildGetByIdGetItem(this.orderTable, orderId))
            .item();
    if (item == null || item.isEmpty()) {
      throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
    }
    return OrderItemMapper.toDomain(item);
  }

}

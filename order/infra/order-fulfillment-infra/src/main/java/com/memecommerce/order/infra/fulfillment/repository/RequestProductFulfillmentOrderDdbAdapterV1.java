package com.memecommerce.order.infra.fulfillment.repository;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.mapper.OrderItemMapper;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.infra.fulfillment.mapper.RequestProductFulfillmentOrderDdbRequestMapper;
import com.memecommerce.order.infra.fulfillment.validator.RequestProductFulfillmentOrderValidator;
import com.memecommerce.order.port.fulfillment.usecase.command.RequestProductFulfillmentCommand;
import com.memecommerce.order.port.fulfillment.usecase.command.ShipProductOrderCommand;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

public class RequestProductFulfillmentOrderDdbAdapterV1 {
  private static final String OUTBOX_TYPE = OrderDdbSchema.OUTBOX_TYPE_FULFILLMENT_REQUESTED;

  private final DynamoDbClient dynamoDbClient;
  private final String orderTable;
  private final String outboxTable;
  private final RequestProductFulfillmentOrderValidator validator;

  public RequestProductFulfillmentOrderDdbAdapterV1(
      DynamoDbClient dynamoDbClient,
      String orderTable,
      String outboxTable,
      RequestProductFulfillmentOrderValidator validator) {
    this.dynamoDbClient = dynamoDbClient;
    this.orderTable = orderTable;
    this.outboxTable = outboxTable;
    this.validator = validator;
  }

  public Order request(RequestProductFulfillmentCommand command, Instant requestedAt) {
    validator.validateRequest(command, requestedAt);

    Order before = getById(command.orderId());
    if (isAlreadyRequested(before, command.idempotencyKey())) {
      return before;
    }

    try {
      dynamoDbClient.transactWriteItems(
          RequestProductFulfillmentOrderDdbRequestMapper.buildRequestTransactWriteItems(
              this.orderTable,
              command,
              requestedAt,
              this.outboxTable,
              before));
      return getById(command.orderId());
    } catch (TransactionCanceledException exception) {
      Order current = getById(command.orderId());
      if (isAlreadyRequested(current, command.idempotencyKey())) {
        return current;
      }
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  public Order ship(ShipProductOrderCommand command, Instant shippedAt) {
    validator.validateShip(command, shippedAt);
    Order before = getById(command.getOrderId());
    if (before.getStatus() == OrderStatus.SHIPPING
        && command.getIdempotencyKey().equals(before.getIdempotencyKey())) {
      return before;
    }

    try {
      dynamoDbClient.transactWriteItems(
          RequestProductFulfillmentOrderDdbRequestMapper.buildShipTransactWriteItems(
              this.orderTable,
              command,
              shippedAt,
              this.outboxTable,
              before));
      return getById(command.getOrderId());
    } catch (TransactionCanceledException exception) {
      Order current = getById(command.getOrderId());
      if (current.getStatus() == OrderStatus.SHIPPING
          && command.getIdempotencyKey().equals(current.getIdempotencyKey())) {
        return current;
      }
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  private Order getById(String orderId) {
    validator.validateOrderId(orderId);
    Map<String, AttributeValue> item =
        dynamoDbClient
            .getItem(
                RequestProductFulfillmentOrderDdbRequestMapper.buildGetByIdGetItem(this.orderTable, orderId))
            .item();
    if (item == null || item.isEmpty()) {
      throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
    }
    return OrderItemMapper.toDomain(item);
  }

  private boolean isAlreadyRequested(Order order, String idempotencyKey) {
    return order.getStatus() == OrderStatus.FULFILLMENT_REQUESTED
        && idempotencyKey.equals(order.getIdempotencyKey());
  }

}

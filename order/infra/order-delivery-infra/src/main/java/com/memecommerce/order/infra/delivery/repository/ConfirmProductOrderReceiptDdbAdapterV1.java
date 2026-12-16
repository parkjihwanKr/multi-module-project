package com.memecommerce.order.infra.delivery.repository;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.mapper.OrderItemMapper;
import com.memecommerce.order.infra.delivery.mapper.ConfirmProductOrderReceiptDdbRequestMapper;
import com.memecommerce.order.infra.delivery.validator.ConfirmProductOrderReceiptValidator;
import com.memecommerce.order.port.delivery.usecase.command.ConfirmProductOrderReceiptCommand;
import com.memecommerce.order.port.delivery.usecase.result.ConfirmProductOrderReceiptResult;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

public class ConfirmProductOrderReceiptDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String orderTable;
  private final ConfirmProductOrderReceiptValidator validator;

  public ConfirmProductOrderReceiptDdbAdapterV1(
      DynamoDbClient dynamoDbClient,
      String orderTable,
      ConfirmProductOrderReceiptValidator validator) {
    this.dynamoDbClient = dynamoDbClient;
    this.orderTable = orderTable;
    this.validator = validator;
  }

  public ConfirmProductOrderReceiptResult confirm(
      ConfirmProductOrderReceiptCommand command, Instant confirmedAt) {
    validator.validate(command, confirmedAt);

    // Order 도메인이 이미 CONFIRMED 상태로 전이된 상태면 바로 응답
    Order before = getById(command.orderId());
    if (before.getOrderType() == com.memecommerce.order.domain.entity.OrderType.ORDER && !before.isPhysicalProductOrder())
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    if (before.getStatus() == OrderStatus.CONFIRMED
        && command.idempotencyKey().equals(before.getIdempotencyKey())) {
      return new ConfirmProductOrderReceiptResult(before.getId(), before.getStatus().getCode());
    }

    try {
      dynamoDbClient.transactWriteItems(
          ConfirmProductOrderReceiptDdbRequestMapper.buildConfirmTransactWriteItems(
              this.orderTable,
              command,
              confirmedAt));
    } catch (TransactionCanceledException exception) {
      Order current = getById(command.orderId());
      if (current.getStatus() == OrderStatus.CONFIRMED
          && command.idempotencyKey().equals(current.getIdempotencyKey())) {
        return new ConfirmProductOrderReceiptResult(current.getId(), current.getStatus().getCode());
      }
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }

    Order confirmed = getById(command.orderId());
    return new ConfirmProductOrderReceiptResult(confirmed.getId(), confirmed.getStatus().getCode());
  }

  private Order getById(String orderId) {
    Map<String, AttributeValue> item =
        dynamoDbClient
            .getItem(
                ConfirmProductOrderReceiptDdbRequestMapper.buildGetByIdGetItem(this.orderTable, orderId))
            .item();
    if (item == null || item.isEmpty())
      throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
    return OrderItemMapper.toDomain(item);
  }

}

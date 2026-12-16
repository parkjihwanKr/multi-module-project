package com.memecommerce.order.infra.delivery.repository;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.mapper.OrderItemMapper;
import com.memecommerce.order.infra.delivery.mapper.AutoConfirmCompletedOrderDdbRequestMapper;
import com.memecommerce.order.port.delivery.usecase.command.AutoConfirmCompletedOrderCommand;
import com.memecommerce.order.port.delivery.usecase.result.AutoConfirmCompletedOrderResult;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

public class AutoConfirmCompletedOrderDdbAdapterV1 {
  private static final long AUTO_CONFIRM_DELAY_MILLIS = 7L * 24 * 60 * 60 * 1000;
  private final DynamoDbClient dynamoDbClient;
  private final String orderTable;

  public AutoConfirmCompletedOrderDdbAdapterV1(DynamoDbClient dynamoDbClient, String orderTable) {
    this.dynamoDbClient = dynamoDbClient;
    this.orderTable = orderTable;
  }

  public AutoConfirmCompletedOrderResult confirm(
      AutoConfirmCompletedOrderCommand command, Instant now) {
    Order before = getById(command.getOrderId());
    Instant cutoff = now.minusMillis(AUTO_CONFIRM_DELAY_MILLIS);
    if (!isDue(before, cutoff)) return result(before, false);
    try {
      dynamoDbClient.transactWriteItems(
          AutoConfirmCompletedOrderDdbRequestMapper.buildConfirmTransactWriteItems(
              this.orderTable,
              command,
              now,
              cutoff,
              before));
    } catch (TransactionCanceledException exception) {
      Order current = getById(command.getOrderId());
      if (!isDue(current, cutoff)) return result(current, false);
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
    return result(getById(command.getOrderId()), true);
  }

  public void confirmDueProducts(Instant now) {
    var request = QueryRequest.builder()
        .tableName(orderTable)
        .indexName("completedOrderDueIndex")
        .keyConditionExpression("#status = :completed AND completedAt <= :cutoff")
        .expressionAttributeNames(Map.of("#status", "status"))
        .filterExpression("attribute_not_exists(refundReviewKey) AND (orderType = :product OR physicalOrder = :physical)")
        .expressionAttributeValues(Map.of(
            ":product", AttributeValue.fromS(OrderType.PRODUCT.getCode()),
            ":physical", AttributeValue.fromBool(true),
            ":completed", AttributeValue.fromS(OrderStatus.COMPLETED.getCode()),
            ":cutoff", AttributeValue.fromN(Long.toString(now.minusMillis(AUTO_CONFIRM_DELAY_MILLIS).toEpochMilli()))))
        .limit(25)
        .build();
    int processed = 0;
    for (var page : dynamoDbClient.queryPaginator(request)) {
      for (var item : page.items()) {
        confirm(AutoConfirmCompletedOrderCommand.of(item.get("id").s()), now);
        if (++processed == 25) return;
      }
    }
  }

  private static boolean isDue(Order order, Instant cutoff) {
    if (order.getRefundReviewKey() != null) return false;
    Instant eligibleAt = switch (order.getOrderType()) {
      case PRODUCT, ORDER -> order.isPhysicalProductOrder() && order.getStatus() == OrderStatus.COMPLETED
          ? order.getCompletedAt() : null;
      case EMOJI, MEME_EMOJI -> order.getStatus() == OrderStatus.PAID ? order.getPaidAt() : null;
      default -> null;
    };
    return eligibleAt != null && !eligibleAt.isAfter(cutoff);
  }

  private Order getById(String orderId) {
    Map<String, AttributeValue> item =
        dynamoDbClient
            .getItem(
                AutoConfirmCompletedOrderDdbRequestMapper.buildGetByIdGetItem(this.orderTable, orderId))
            .item();
    if (item == null || item.isEmpty())
      throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
    return OrderItemMapper.toDomain(item);
  }

  private static AutoConfirmCompletedOrderResult result(Order order, boolean transitioned) {
    return new AutoConfirmCompletedOrderResult(
        order.getId(), order.getStatus().getCode(), transitioned);
  }

}

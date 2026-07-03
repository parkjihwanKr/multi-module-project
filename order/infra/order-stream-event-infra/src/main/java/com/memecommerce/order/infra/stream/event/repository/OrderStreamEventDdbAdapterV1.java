package com.memecommerce.order.infra.stream.event.repository;

import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.mapper.OrderOutboxEventRequestMapper;
import com.memecommerce.order.infra.ddb.supoort.OrderRepositorySupport;
import java.time.Instant;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

public class OrderStreamEventDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String outboxTable;

  public OrderStreamEventDdbAdapterV1(DynamoDbClient dynamoDbClient, String outboxTable) {
    this.dynamoDbClient = OrderRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.outboxTable = OrderRepositorySupport.requireTable(outboxTable);
  }

  public void markOutboxPublished(String outboxId, Instant now) {
    updateRequired(() -> dynamoDbClient.updateItem(
        OrderOutboxEventRequestMapper.buildOutboxPublishedUpdate(outboxTable, outboxId, now)));
  }

  private static void updateRequired(Runnable update) {
    try {
      update.run();
    } catch (ConditionalCheckFailedException e) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }
}

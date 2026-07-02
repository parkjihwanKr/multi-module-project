package com.memecommerce.order.infra.event.repository;

import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.supoort.OrderRepositorySupport;
import com.memecommerce.order.infra.event.mapper.OrderOutboxEventRequestMapper;
import java.time.Instant;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

public class OrderEventDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String outboxTable;

  public OrderEventDdbAdapterV1(DynamoDbClient dynamoDbClient, String outboxTable) {
    this.dynamoDbClient = OrderRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.outboxTable = OrderRepositorySupport.requireTable(outboxTable);
  }

  public void markOutboxPublished(String outboxId, Instant now) {
    updateRequired(() -> dynamoDbClient.updateItem(
        OrderOutboxEventRequestMapper.buildOutboxPublishedUpdate(outboxTable, outboxId, now)));
  }

  public void markOutboxProcessing(String outboxId, Instant now) {
    updateRequired(() -> dynamoDbClient.updateItem(
        OrderOutboxEventRequestMapper.buildOutboxProcessingUpdate(outboxTable, outboxId, now)));
  }

  public void markOutboxDone(String outboxId, Instant now) {
    updateRequired(() -> dynamoDbClient.updateItem(
        OrderOutboxEventRequestMapper.buildOutboxDoneUpdate(outboxTable, outboxId, now)));
  }

  public void markOutboxFailed(String outboxId, String lastError, Instant now) {
    updateRequired(() -> dynamoDbClient.updateItem(
        OrderOutboxEventRequestMapper.buildOutboxFailedUpdate(
            outboxTable, outboxId, lastError, now)));
  }

  public boolean tryMarkOutboxProcessing(String outboxId, Instant now) {
    try {
      dynamoDbClient.updateItem(
          OrderOutboxEventRequestMapper.buildTryOutboxProcessingUpdate(outboxTable, outboxId, now));
      return true;
    } catch (ConditionalCheckFailedException e) {
      return false;
    }
  }

  private static void updateRequired(Runnable update) {
    try {
      update.run();
    } catch (ConditionalCheckFailedException e) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }
}

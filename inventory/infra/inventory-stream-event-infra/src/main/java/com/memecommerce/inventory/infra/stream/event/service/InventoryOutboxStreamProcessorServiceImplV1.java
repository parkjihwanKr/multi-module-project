package com.memecommerce.inventory.infra.stream.event.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.inventory.port.stream.event.service.InventoryOutboxStreamProcessorServiceV1;
import com.memecommerce.inventory.port.stream.event.usecase.message.InventoryOutboxMessage;
import java.util.List;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

public class InventoryOutboxStreamProcessorServiceImplV1
    implements InventoryOutboxStreamProcessorServiceV1 {
  private static final String STATUS_PENDING = "PENDING";

  private final SqsClient sqs;
  private final String queueUrl;
  private final ObjectMapper objectMapper;
  private software.amazon.awssdk.services.dynamodb.DynamoDbClient ddb;
  private String outboxTable;

  public InventoryOutboxStreamProcessorServiceImplV1(SqsClient sqs, String queueUrl, ObjectMapper objectMapper,
      software.amazon.awssdk.services.dynamodb.DynamoDbClient ddb, String outboxTable) {
    this(sqs, queueUrl, objectMapper);
    this.ddb = java.util.Objects.requireNonNull(ddb);
    this.outboxTable = java.util.Objects.requireNonNull(outboxTable);
  }

  @Override
  public void recordStockChanges(List<com.memecommerce.inventory.port.stream.event.usecase.message.InventoryStockChangedMessage> messages) {
    for (var message : messages) {
      if (ddb == null) throw new IllegalStateException("재고 변경 Outbox 저장이 구성되지 않았습니다.");
      var s = software.amazon.awssdk.services.dynamodb.model.AttributeValue.fromS(message.inventoryId());
      var time = software.amazon.awssdk.services.dynamodb.model.AttributeValue.fromN(Long.toString(message.occurredAt()));
      try {
        ddb.putItem(software.amazon.awssdk.services.dynamodb.model.PutItemRequest.builder().tableName(outboxTable)
            .item(java.util.Map.of("id", software.amazon.awssdk.services.dynamodb.model.AttributeValue.fromS("STOCK#" + message.eventId()),
                "type", software.amazon.awssdk.services.dynamodb.model.AttributeValue.fromS("INVENTORY_STOCK_CHANGED"),
                "status", software.amazon.awssdk.services.dynamodb.model.AttributeValue.fromS(STATUS_PENDING),
                "productId", s, "createdAt", time, "updatedAt", time))
            .conditionExpression("attribute_not_exists(id)").build());
      } catch (software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException ignored) {
        // 동일 Stream 이벤트 재전달은 기존 Outbox를 유지한다.
      }
    }
  }

  public InventoryOutboxStreamProcessorServiceImplV1(
      SqsClient sqs, String queueUrl, ObjectMapper objectMapper) {
    if (sqs == null) {
      throw new IllegalArgumentException("sqs is required");
    }
    if (queueUrl == null || queueUrl.isBlank()) {
      throw new IllegalArgumentException("queueUrl is required");
    }
    if (objectMapper == null) {
      throw new IllegalArgumentException("objectMapper is required");
    }
    this.sqs = sqs;
    this.queueUrl = queueUrl;
    this.objectMapper = objectMapper;
  }

  @Override
  public void publishToQueue(List<InventoryOutboxMessage> messages) {
    if (messages == null || messages.isEmpty()) {
      return;
    }
    for (InventoryOutboxMessage message : messages) {
      if (!isPublishable(message)) {
        continue;
      }
      publish(message);
    }
  }

  private boolean isPublishable(InventoryOutboxMessage message) {
    return message != null
        && message.id() != null
        && !message.id().isBlank()
        && STATUS_PENDING.equals(message.status());
  }

  private void publish(InventoryOutboxMessage message) {
    try {
      SendMessageRequest.Builder builder =
          SendMessageRequest.builder()
              .queueUrl(queueUrl)
              .messageBody(objectMapper.writeValueAsString(message));
      if (queueUrl.endsWith(".fifo")) {
        builder.messageGroupId("inventory-outbox").messageDeduplicationId(message.id());
      }
      sqs.sendMessage(builder.build());
    } catch (Exception e) {
      throw new RuntimeException("Inventory outbox SQS publish failed", e);
    }
  }
}

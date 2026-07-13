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

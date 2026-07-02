package com.memecommerce.emoji.entitlement.infra.stream.event.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.emoji.entitlement.port.stream.event.service.EmojiEntitlementOutboxStreamProcessorServiceV1;
import com.memecommerce.emoji.entitlement.port.stream.event.service.usecase.message.EmojiEntitlementOutboxStreamMessage;
import java.util.List;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

@RequiredArgsConstructor
public class EmojiEntitlementOutboxStreamProcessorServiceImplV1
    implements EmojiEntitlementOutboxStreamProcessorServiceV1 {
  private static final String STATUS_PENDING = "PENDING";

  private final SqsClient sqs;
  private final String queueUrl;
  private final ObjectMapper objectMapper;
  @Override
  public void publishToQueue(List<EmojiEntitlementOutboxStreamMessage> messages) {
    if (messages == null || messages.isEmpty()) return;

    for (EmojiEntitlementOutboxStreamMessage message : messages) {
      if (!isPublishable(message)) {
        continue;
      }
      publish(message);
    }
  }
  private boolean isPublishable(EmojiEntitlementOutboxStreamMessage message) {
    return message != null
        && message.id() != null
        && !message.id().isBlank()
        && STATUS_PENDING.equals(message.status());
  }

  private void publish(EmojiEntitlementOutboxStreamMessage message) {
    try {
      SendMessageRequest.Builder builder =
          SendMessageRequest.builder()
              .queueUrl(queueUrl)
              .messageBody(objectMapper.writeValueAsString(message));
      if (queueUrl.endsWith(".fifo")) {
        builder.messageGroupId("emoji-entitlement-outbox").messageDeduplicationId(message.id());
      }
      sqs.sendMessage(builder.build());
    } catch (Exception e) {
      throw new RuntimeException("emojiEntitlement outbox SQS publish failed", e);
    }
  }
}

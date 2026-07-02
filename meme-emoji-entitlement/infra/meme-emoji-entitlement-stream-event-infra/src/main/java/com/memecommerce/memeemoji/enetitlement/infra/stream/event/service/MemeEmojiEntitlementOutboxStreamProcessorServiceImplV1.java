package com.memecommerce.memeemoji.enetitlement.infra.stream.event.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.memeemoji.enetitlement.infra.stream.event.constants.MemeEmojiEntitlementConstants;
import com.memecommerce.memeemoji.entitlement.port.stream.event.service.MemeEmojiEntitlementOutboxStreamProcessorServiceV1;
import com.memecommerce.memeemoji.entitlement.port.stream.event.usecase.message.MemeEmojiEntitlementOutboxStreamMessage;
import java.util.List;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

@RequiredArgsConstructor
public class MemeEmojiEntitlementOutboxStreamProcessorServiceImplV1
    implements MemeEmojiEntitlementOutboxStreamProcessorServiceV1 {
  private static final String STATUS_PENDING = "PENDING";

  private final SqsClient sqs;
  private final String queueUrl;
  private final ObjectMapper objectMapper;
  @Override
  public void publishToQueue(List<MemeEmojiEntitlementOutboxStreamMessage> messages) {
    if (messages == null || messages.isEmpty()) return;

    for (MemeEmojiEntitlementOutboxStreamMessage message : messages) {
      if (!isPublishable(message)) {
        continue;
      }
      publish(message);
    }
  }
  private boolean isPublishable(MemeEmojiEntitlementOutboxStreamMessage message) {
    return message != null
        && message.id() != null
        && !message.id().isBlank()
        && STATUS_PENDING.equals(message.status());
  }

  private void publish(MemeEmojiEntitlementOutboxStreamMessage message) {
    try {
      SendMessageRequest.Builder builder =
          SendMessageRequest.builder()
              .queueUrl(queueUrl)
              .messageBody(objectMapper.writeValueAsString(message));
      if (queueUrl.endsWith(".fifo")) {
        builder
            .messageGroupId(MemeEmojiEntitlementConstants.MESSAGE_GROUP_ID)
            .messageDeduplicationId(message.id());
      }
      sqs.sendMessage(builder.build());
    } catch (Exception e) {
      throw new RuntimeException("emojiEntitlement outbox SQS publish failed", e);
    }
  }
}

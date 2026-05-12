package com.memecommerce.platform.aws.sqs;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Objects;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

/** Shared SQS JSON publisher. Domain modules own message schemas. */
public class SqsEventPublisher {
  private final SqsClient sqs;
  private final ObjectMapper om;

  public SqsEventPublisher(ObjectMapper om) {
    this(SqsClients.sqs(), om);
  }

  public SqsEventPublisher(SqsClient sqs, ObjectMapper om) {
    this.sqs = Objects.requireNonNull(sqs, "sqs is required");
    this.om = Objects.requireNonNull(om, "objectMapper is required");
  }

  public void publish(String queueUrl, Object payload) {
    publish(queueUrl, payload, null, null);
  }

  public void publish(String queueUrl, Object payload, String messageGroupId, String deduplicationId) {
    if (queueUrl == null || queueUrl.isBlank())
      throw new IllegalArgumentException("queueUrl is required");
    if (payload == null)
      throw new IllegalArgumentException("payload is required");

    final String body;
    try {
      body = om.writeValueAsString(payload);
    } catch (Exception e) {
      throw new RuntimeException("Failed to serialize payload to JSON", e);
    }

    SendMessageRequest.Builder b = SendMessageRequest.builder()
        .queueUrl(queueUrl)
        .messageBody(body);

    if (messageGroupId != null && !messageGroupId.isBlank()) {
      b.messageGroupId(messageGroupId);
    }
    if (deduplicationId != null && !deduplicationId.isBlank()) {
      b.messageDeduplicationId(deduplicationId);
    }

    sqs.sendMessage(b.build());
  }

  public <T> T parseBody(String body, Class<T> type) {
    if (body == null || body.isBlank())
      throw new IllegalArgumentException("body is blank");

    try {
      return om.readValue(body, type);
    } catch (Exception e) {
      throw new RuntimeException("Failed to parse SQS body JSON", e);
    }
  }

  public <T> T parseBody(String body, TypeReference<T> typeRef) {
    if (body == null || body.isBlank())
      throw new IllegalArgumentException("body is blank");

    try {
      return om.readValue(body, typeRef);
    } catch (Exception e) {
      throw new RuntimeException("Failed to parse SQS body JSON", e);
    }
  }
}

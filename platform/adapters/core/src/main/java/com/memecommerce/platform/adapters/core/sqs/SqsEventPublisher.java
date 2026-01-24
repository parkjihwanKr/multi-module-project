package com.memecommerce.platform.adapters.core.sqs;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Objects;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

/**
 * 공통 SQS 이벤트 발행기
 * - payload(Object) -> JSON 직렬화 후 전송
 * - FIFO 사용 시 groupId/dedupId 지원
 *
 * NOTE:
 * - 도메인 이벤트 DTO는 모듈별로 유지하고, 여기서는 "전송"만 담당한다.
 */
public class SqsEventPublisher {

  private final SqsClient sqs;
  private final ObjectMapper om;

  public SqsEventPublisher(SqsClient sqs, ObjectMapper om) {
    this.sqs = Objects.requireNonNull(sqs, "sqs is required");
    this.om = Objects.requireNonNull(om, "objectMapper is required");
  }

  /**
   * 표준 publish
   *
   * @param queueUrl SQS queue url
   * @param payload  JSON으로 직렬화될 객체
   */
  public void publish(String queueUrl, Object payload) {
    publish(queueUrl, payload, null, null);
  }

  /**
   * FIFO publish (Standard Queue에도 group/dedup 넣으면 무시될 수 있음)
   *
   * @param queueUrl SQS queue url
   * @param payload  JSON으로 직렬화될 객체
   * @param messageGroupId FIFO group id (nullable)
   * @param deduplicationId FIFO dedup id (nullable)
   */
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

    // FIFO면 group/dedup 필요 (standard queue면 AWS가 무시할 수 있음)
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

package com.memecommerce.platform.aws.sqs;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Objects;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

public class SqsEventPublisher {
  private final SqsClient sqs;
  private final ObjectMapper om;

  public SqsEventPublisher(ObjectMapper om) {
    // 1) 기본 SqsClient를 사용해 Publisher 생성
    this(SqsClients.sqs(), om);
  }

  public SqsEventPublisher(SqsClient sqs, ObjectMapper om) {
    // 1) SQS 클라이언트 필수값 검증
    this.sqs = Objects.requireNonNull(sqs, "sqs는 필수입니다.");

    // 2) JSON 직렬화/역직렬화 ObjectMapper 필수값 검증
    this.om = Objects.requireNonNull(om, "objectMapper는 필수입니다.");
  }

  public void publish(String queueUrl, Object payload) {
    // 1) 일반 큐 메시지 발행
    publish(queueUrl, payload, null, null);
  }

  public void publish(String queueUrl, Object payload, String messageGroupId, String deduplicationId) {
    // 1) 메시지 발행 대상 Queue URL 검증
    if (queueUrl == null || queueUrl.isBlank()) {
      throw new IllegalArgumentException("queueUrl은 필수입니다.");
    }

    // 2) 메시지 payload 검증
    if (payload == null) {
      throw new IllegalArgumentException("payload는 필수입니다.");
    }

    final String body;
    try {
      // 3) payload를 SQS 메시지 body JSON으로 변환
      body = om.writeValueAsString(payload);
    } catch (Exception e) {
      throw new RuntimeException("payload를 JSON으로 직렬화하지 못했습니다.", e);
    }

    // 4) SQS SendMessage 요청 생성
    SendMessageRequest.Builder b =
        SendMessageRequest.builder()
            .queueUrl(queueUrl)
            .messageBody(body);

    // 5) FIFO 큐인 경우 messageGroupId 설정
    if (messageGroupId != null && !messageGroupId.isBlank()) {
      b.messageGroupId(messageGroupId);
    }

    // 6) FIFO 큐인 경우 deduplicationId 설정
    if (deduplicationId != null && !deduplicationId.isBlank()) {
      b.messageDeduplicationId(deduplicationId);
    }

    // 7) SQS 메시지 발행
    sqs.sendMessage(b.build());
  }

  public <T> T parseBody(String body, Class<T> type) {
    // 1) SQS 메시지 body 검증
    if (body == null || body.isBlank()) {
      throw new IllegalArgumentException("body는 비어 있을 수 없습니다.");
    }

    try {
      // 2) SQS 메시지 body를 지정 타입으로 역직렬화
      return om.readValue(body, type);
    } catch (Exception e) {
      throw new RuntimeException("SQS body JSON을 파싱하지 못했습니다.", e);
    }
  }

  public <T> T parseBody(String body, TypeReference<T> typeRef) {
    // 1) SQS 메시지 body 검증
    if (body == null || body.isBlank()) {
      throw new IllegalArgumentException("body는 비어 있을 수 없습니다.");
    }

    try {
      // 2) SQS 메시지 body를 TypeReference 기준으로 역직렬화
      return om.readValue(body, typeRef);
    } catch (Exception e) {
      throw new RuntimeException("SQS body JSON을 파싱하지 못했습니다.", e);
    }
  }
}
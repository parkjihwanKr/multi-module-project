package com.memecommerce.platform.aws.sqs;

import com.memecommerce.common.api.exception.GlobalCustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.GlobalValidationAssert;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;
import software.amazon.awssdk.core.exception.SdkException;

public class SqsEventPublisher {
  private final SqsClient sqs;
  private final ObjectMapper om;

  public SqsEventPublisher(ObjectMapper om) {
    // 1) 기본 SqsClient를 사용해 Publisher 생성
    this(SqsClients.sqs(), om);
  }

  public SqsEventPublisher(SqsClient sqs, ObjectMapper om) {
    // 1) SQS 클라이언트 필수값 검증
    this.sqs = GlobalValidationAssert.requireNonNull("sqs", sqs);

    // 2) JSON 직렬화/역직렬화 ObjectMapper 필수값 검증
    this.om = GlobalValidationAssert.requireNonNull("objectMapper", om);
  }

  public void publish(String queueUrl, Object payload) {
    // 1) 일반 큐 메시지 발행
    publish(queueUrl, payload, null, null);
  }

  public void publish(String queueUrl, Object payload, String messageGroupId, String deduplicationId) {
    // 1) 메시지 발행 대상 Queue URL 검증
    if (queueUrl == null || queueUrl.isBlank()) {
      throw new GlobalCustomException(GlobalExceptionCode.VALIDATION_ERROR, "queueUrl은 필수입니다.");
    }

    // 2) 메시지 payload 검증
    if (payload == null) {
      throw new GlobalCustomException(GlobalExceptionCode.VALIDATION_ERROR, "payload는 필수입니다.");
    }

    final String body;
    try {
      // 3) payload를 SQS 메시지 body JSON으로 변환
      body = om.writeValueAsString(payload);
    } catch (Exception e) {
      throw new GlobalCustomException(GlobalExceptionCode.PLATFORM_SERIALIZATION_ERROR, e);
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
    send(b.build());
  }

  public void publishDelayed(String queueUrl, Object payload, int delaySeconds) {
    GlobalValidationAssert.requireNonNull("payload", payload);
    if (queueUrl == null || queueUrl.isBlank() || queueUrl.endsWith(".fifo") || delaySeconds < 0 || delaySeconds > 900)
      throw new GlobalCustomException(GlobalExceptionCode.VALIDATION_ERROR, "지연 발행에는 표준 큐와 0~900초 지연이 필요합니다.");
    try {
      send(SendMessageRequest.builder().queueUrl(queueUrl)
          .messageBody(om.writeValueAsString(payload)).delaySeconds(delaySeconds).build());
    } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
      throw new GlobalCustomException(GlobalExceptionCode.PLATFORM_SERIALIZATION_ERROR, e);
    }
  }

  public <T> T parseBody(String body, Class<T> type) {
    // 1) SQS 메시지 body 검증
    if (body == null || body.isBlank()) {
      throw new GlobalCustomException(GlobalExceptionCode.VALIDATION_ERROR, "body는 비어 있을 수 없습니다.");
    }

    try {
      // 2) SQS 메시지 body를 지정 타입으로 역직렬화
      return om.readValue(body, type);
    } catch (Exception e) {
      throw new GlobalCustomException(GlobalExceptionCode.SQS_JSON_PARSE_ERROR, e);
    }
  }

  public <T> T parseBody(String body, TypeReference<T> typeRef) {
    // 1) SQS 메시지 body 검증
    if (body == null || body.isBlank()) {
      throw new GlobalCustomException(GlobalExceptionCode.VALIDATION_ERROR, "body는 비어 있을 수 없습니다.");
    }

    try {
      // 2) SQS 메시지 body를 TypeReference 기준으로 역직렬화
      return om.readValue(body, typeRef);
    } catch (Exception e) {
      throw new GlobalCustomException(GlobalExceptionCode.SQS_JSON_PARSE_ERROR, e);
    }
  }
  private void send(SendMessageRequest request) {
    try {
      sqs.sendMessage(request);
    } catch (SdkException e) {
      throw new GlobalCustomException(GlobalExceptionCode.SQS_PUBLISH_FAILED, e);
    }
  }
}

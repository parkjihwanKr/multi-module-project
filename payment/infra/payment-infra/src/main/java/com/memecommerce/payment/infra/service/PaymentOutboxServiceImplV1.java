package com.memecommerce.payment.infra.service;

import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import com.memecommerce.payment.infra.outbox.PaymentOutbox;
import com.memecommerce.payment.infra.outbox.PaymentOutboxEventType;
import com.memecommerce.payment.infra.outbox.PaymentOutboxStatus;
import com.memecommerce.payment.infra.repository.PaymentOutboxRepositoryImplV1;
import java.time.Instant;
import java.util.Map;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentOutboxServiceImplV1 {

  private final PaymentOutboxRepositoryImplV1 paymentOutboxRepository;

  public boolean markProcessingIfPending(Map<String, AttributeValue> newImage) {
    PaymentOutbox current = fromStreamImage(newImage);
    if (current == null) return false;
    return paymentOutboxRepository.markProcessingIfPending(current);
  }

  public boolean markDoneIfProcessing(Map<String, AttributeValue> newImage) {
    PaymentOutbox current = fromStreamImage(newImage);
    if (current == null) return false;
    return paymentOutboxRepository.markDoneIfProcessing(current);
  }

  public boolean markFailedIfProcessing(Map<String, AttributeValue> newImage) {
    PaymentOutbox current = fromStreamImage(newImage);
    if (current == null) return false;
    return paymentOutboxRepository.markFailedIfProcessing(current);
  }

  public boolean markFailedIfPending(Map<String, AttributeValue> newImage) {
    PaymentOutbox current = fromStreamImage(newImage);
    if (current == null) return false;
    return paymentOutboxRepository.markFailedIfPending(current);
  }

  // ---- stream -> entity (최소 필드만) ----
  private static PaymentOutbox fromStreamImage(Map<String, AttributeValue> img) {
    if (img == null || img.isEmpty()) return null;

    String id = s(img, "id");
    String eventTypeRaw = s(img, "eventType");
    String statusRaw = s(img, "status");
    Long ver = n(img, "ver");
    String orderId = s(img, "orderId");
    String paymentId = s(img, "paymentId");
    Instant createdAt = i(img, "createdAt");
    Instant updatedAt = i(img, "updatedAt");

    if (id == null || id.isBlank()) return null;
    if (orderId == null || orderId.isBlank()) return null;
    if (paymentId == null || paymentId.isBlank()) return null;
    if (createdAt == null) createdAt = Instant.EPOCH;
    if (updatedAt == null) updatedAt = createdAt;

    // converter가 code를 저장한다고 가정: statusRaw는 "pending"/"processing"/...
    PaymentOutboxStatus status = parseStatusByCode(statusRaw);
    PaymentOutboxEventType eventType = parseEventType(eventTypeRaw);

    if (status == null || eventType == null) return null;

    return PaymentOutbox.Builder.builder()
        .id(id)
        .eventType(eventType)
        .status(status)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .ver(ver)
        .orderId(orderId)
        .paymentId(paymentId)
        .build();
  }

  private static PaymentOutboxStatus parseStatusByCode(String raw) {
    if (raw == null) return null;
    for (PaymentOutboxStatus s : PaymentOutboxStatus.values()) {
      if (s.getCode().equals(raw)) return s;
    }
    return null;
  }

  private static PaymentOutboxEventType parseEventType(String raw) {
    if (raw == null) return null;
    // eventType converter가 name 저장이면 아래로 충분
    for (PaymentOutboxEventType t : PaymentOutboxEventType.values()) {
      if (t.name().equals(raw)) return t;
      // 만약 code가 있다면 t.getCode().equals(raw)도 추가
    }
    return null;
  }

  private static String s(Map<String, AttributeValue> img, String k) {
    AttributeValue v = img.get(k);
    return v == null ? null : v.getS();
  }

  private static Long n(Map<String, AttributeValue> img, String k) {
    AttributeValue v = img.get(k);
    if (v == null || v.getN() == null) return null;
    try { return Long.parseLong(v.getN()); } catch (Exception e) { return null; }
  }

  private static Instant i(Map<String, AttributeValue> img, String k) {
    AttributeValue v = img.get(k);
    if (v == null) return null;
    // InstantEpochMillisConverter를 쓰고 있으니 DDB에는 epoch millis(N)로 들어갔을 가능성 높음
    if (v.getN() != null) {
      try { return Instant.ofEpochMilli(Long.parseLong(v.getN())); }
      catch (Exception ignore) { }
    }
    return null;
  }
}

package com.memecommerce.payment.infra.outbox.factory;

import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import com.memecommerce.payment.infra.outbox.PaymentOutbox;
import com.memecommerce.payment.infra.outbox.PaymentOutboxEventType;
import com.memecommerce.payment.infra.outbox.PaymentOutboxStatus;
import java.util.Map;

public class PaymentOutboxFactory {

  public PaymentOutbox toOutbox(Map<String, AttributeValue> img) {
    // Stream record의 AttributeValue는 AWS Lambda events 모델 타입임.
    // PaymentOutbox는 Enhanced Client용 @DynamoDbImmutable이라 여기서 직접 매핑.
    String id = s(img, "id");
    String eventType = s(img, "eventType");
    String status = s(img, "status");
    String orderId = s(img, "orderId");
    String paymentId = s(img, "paymentId");

    // ver는 N 타입일 가능성
    Long ver = nLongOrNull(img, "ver");

    InstantMillis createdAt = instantMillis(img, "createdAt");
    InstantMillis updatedAt = instantMillis(img, "updatedAt");

    return PaymentOutbox.Builder.builder()
        .id(id)
        .eventType(PaymentOutboxEventType.valueOf(eventType))
        .status(PaymentOutboxStatus.valueOf(status))
        .createdAt(createdAt.toInstant())
        .updatedAt(updatedAt.toInstant())
        .ver(ver)
        .orderId(orderId)
        .paymentId(paymentId)
        .build();
  }

  private static String s(
      Map<String, AttributeValue> img, String k) {
    var v = img.get(k);
    return (v == null) ? null : v.getS();
  }

  private static Long nLongOrNull(
      Map<String, AttributeValue> img, String k) {
    var v = img.get(k);
    if (v == null || v.getN() == null) return null;
    return Long.parseLong(v.getN());
  }

  private static InstantMillis instantMillis(
      Map<String, AttributeValue> img, String k) {
    var v = img.get(k);
    if (v == null || v.getN() == null) return new InstantMillis(0L);
    return new InstantMillis(Long.parseLong(v.getN()));
  }

  private static final class InstantMillis {
    private final long millis;
    private InstantMillis(long millis) { this.millis = millis; }
    private java.time.Instant toInstant() { return java.time.Instant.ofEpochMilli(millis); }
  }
}

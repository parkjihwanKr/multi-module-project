package com.memecommerce.payment.infra.repository;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.payment.infra.outbox.PaymentOutbox;
import com.memecommerce.payment.infra.outbox.PaymentOutboxStatus;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.UpdateItemEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

@RequiredArgsConstructor
public class PaymentOutboxRepositoryImplV1 {

  private final DynamoDbTable<PaymentOutbox> table;
  private final Clock clock;

  public PaymentOutboxRepositoryImplV1(
      DynamoDbEnhancedClient enhanced, String tableName, Clock clock) {
    this.table = enhanced.table(
        tableName, TableSchema.fromImmutableClass(PaymentOutbox.class));
    this.clock = clock;
  }

  public boolean markProcessingIfPending(PaymentOutbox current) {
    return updateStatusIfExpected(current, PaymentOutboxStatus.PENDING, PaymentOutboxStatus.PROCESSING);
  }

  public boolean markDoneIfProcessing(PaymentOutbox current) {
    return updateStatusIfExpected(current, PaymentOutboxStatus.PROCESSING, PaymentOutboxStatus.DONE);
  }

  public boolean markFailedIfProcessing(PaymentOutbox current) {
    return updateStatusIfExpected(current, PaymentOutboxStatus.PROCESSING, PaymentOutboxStatus.FAILED);
  }

  public boolean markFailedIfPending(PaymentOutbox current) {
    return updateStatusIfExpected(current, PaymentOutboxStatus.PENDING, PaymentOutboxStatus.FAILED);
  }

  public boolean updateStatusIfExpected(
      PaymentOutbox current, PaymentOutboxStatus expected, PaymentOutboxStatus toStatus) {
    DomainAssert.requireNonNull("current", current);
    DomainAssert.requireNonNull("expected", expected);
    DomainAssert.requireNonNull("toStatus", toStatus);

    // 스트림 newImage 기준으로 이미 기대상태가 아니면 조용히 종료
    if (current.getStatus() != expected) return false;

    Instant now = Instant.now(clock);

    PaymentOutbox updated = PaymentOutbox.Builder.builder()
        .id(current.getId())
        .eventType(current.getEventType())
        .status(toStatus)
        .createdAt(current.getCreatedAt())
        .updatedAt(now)
        .ver(current.getVer()) // optimistic lock 사용
        .orderId(current.getOrderId())
        .paymentId(current.getPaymentId())
        .build();

    // IMPORTANT: status 저장값이 converter 기준 "code"라고 가정
    Expression cond = Expression.builder()
        .expression("#s = :expected")
        .putExpressionName("#s", "status")
        .putExpressionValue(":expected",
            AttributeValue.builder().s(expected.getCode()).build())
        .build();

    try {
      table.updateItem(UpdateItemEnhancedRequest.builder(PaymentOutbox.class)
          .item(updated)
          .conditionExpression(cond)
          .build());
      return true;
    } catch (ConditionalCheckFailedException e) {
      return false;
    }
  }
}

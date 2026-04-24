package com.memecommerce.payment.infra.repository;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.infra.outbox.PaymentOutbox;
import com.memecommerce.payment.infra.outbox.PaymentOutbox.Builder;
import com.memecommerce.payment.infra.outbox.PaymentOutboxEventType;
import com.memecommerce.payment.infra.outbox.PaymentOutboxStatus;
import com.memecommerce.payment.port.repository.PaymentOutboxRepositoryV1;
import com.memecommerce.payment.port.usecase.query.PaymentOutboxQuery;
import com.memecommerce.payment.port.usecase.query.status.PaymentOutboxStatusPort;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.UpdateItemEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

@RequiredArgsConstructor
public class PaymentOutboxRepositoryImplV1 implements PaymentOutboxRepositoryV1 {

  private final DynamoDbTable<PaymentOutbox> table;
  private final Clock clock;

  public PaymentOutboxRepositoryImplV1(
      DynamoDbEnhancedClient enhanced, String outboxTable, Clock clock) {
    if (enhanced == null)
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_ENH_DDB);
    if (outboxTable == null || outboxTable.isEmpty())
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_TABLE);
    this.table = enhanced.table(
        outboxTable, TableSchema.fromImmutableClass(PaymentOutbox.class));
    this.clock = clock;
  }

  @Override
  public Optional<PaymentOutboxQuery> getOrEmpty(String id) {
    DomainAssert.requireNonBlank("id", id);
    PaymentOutbox item = table.getItem(keyOf(id));
    if (item == null) {
      return Optional.empty();
    }

    PaymentOutboxQuery query = PaymentOutboxQuery.of(
        item.getId(),
        item.getEventType().getCode(),
        PaymentOutboxStatus.transitToPort(item.getStatus()),
        item.getOrderId(),
        item.getVer(),
        item.getCreatedAt(),
        item.getUpdatedAt());
    return Optional.of(query);
  }

  @Override
  public boolean markProcessingIfPending(PaymentOutboxQuery query) {
    return updateStatusIfExpected(query, PaymentOutboxStatusPort.PENDING, PaymentOutboxStatusPort.PROCESSING);
  }

  @Override
  public boolean markDoneIfProcessing(PaymentOutboxQuery query) {
    return updateStatusIfExpected(query, PaymentOutboxStatusPort.PROCESSING, PaymentOutboxStatusPort.DONE);
  }

  @Override
  public boolean markFailedIfProcessing(PaymentOutboxQuery query) {
    return updateStatusIfExpected(query, PaymentOutboxStatusPort.PROCESSING, PaymentOutboxStatusPort.FAILED);
  }

  @Override
  public boolean markFailedIfPending(PaymentOutboxQuery query) {
    return updateStatusIfExpected(query, PaymentOutboxStatusPort.PENDING, PaymentOutboxStatusPort.FAILED);
  }

  @Override
  public boolean markPendingIfProcessing(PaymentOutboxQuery query) {
    return updateStatusIfExpected(query, PaymentOutboxStatusPort.PROCESSING, PaymentOutboxStatusPort.PENDING);
  }

  @Override
  public boolean updateStatusIfExpected(
      PaymentOutboxQuery query,
      PaymentOutboxStatusPort expected,
      PaymentOutboxStatusPort toStatus) {

    DomainAssert.requireNonNull("query", query);
    DomainAssert.requireNonNull("expected", expected);
    DomainAssert.requireNonNull("toStatus", toStatus);

    if (query.getStatus() != expected) return false;

    Instant now = Instant.now(clock);

    PaymentOutbox updated = Builder.builder()
        .id(query.getId())
        .eventType(PaymentOutboxEventType.from(query.getEventType()))
        .status(PaymentOutboxStatus.toInfraStatus(toStatus))
        .createdAt(query.getCreatedAt())
        .updatedAt(now)
        .ver(query.getVer())
        .orderId(query.getOrderId())
        .build();

    Expression cond = Expression.builder()
        .expression("#s = :expected")
        .putExpressionName("#s", "status")
        .putExpressionValue(
            ":expected",
            AttributeValue.builder()
                .s(PaymentOutboxStatus.toInfraStatus(expected).getCode())
                .build())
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

  public static PaymentOutboxStatusPort toPortStatus(PaymentOutboxStatus s) {
    if (s == null) return null;
    return switch (s) {
      case PENDING -> PaymentOutboxStatusPort.PENDING;
      case PROCESSING -> PaymentOutboxStatusPort.PROCESSING;
      case DONE -> PaymentOutboxStatusPort.DONE;
      case FAILED -> PaymentOutboxStatusPort.FAILED;
      case PROCESSED -> null;
      default -> throw new PaymentCustomException(PaymentExceptionCode.NOT_EXIST_STATUS);
    };
  }

  private static Key keyOf(String partitionKey) {
    return Key.builder().partitionValue(partitionKey).build();
  }
}

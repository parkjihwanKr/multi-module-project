package com.memecommerce.payment.infra.event.export.repository;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentItemTargetType;
import com.memecommerce.payment.domain.entity.PaymentStatus;
import com.memecommerce.payment.domain.entity.RefundStatus;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.infra.ddb.constants.PaymentOutboundDdbExpressions;
import com.memecommerce.payment.infra.ddb.constants.PaymentOutboundDdbTokens;
import com.memecommerce.payment.infra.ddb.constants.PaymentOutboundOutboxDdbConstants;
import com.memecommerce.payment.infra.ddb.mapper.PaymentItemMapper;
import com.memecommerce.payment.infra.ddb.schema.PaymentDdbSchema;
import com.memecommerce.payment.infra.ddb.support.PaymentRepositorySupport;
import com.memecommerce.payment.infra.event.export.validator.PaymentEventOutboundValidator;
import com.memecommerce.payment.port.event.export.usecase.command.MarkRefundPaymentCommand;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.Update;

public class PaymentOutboundDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String paymentTable;
  private final String outboxTable;
  private final PaymentEventOutboundValidator validator;

  public PaymentOutboundDdbAdapterV1(
      DynamoDbClient dynamoDbClient,
      String paymentTable,
      String outboxTable,
      PaymentEventOutboundValidator validator) {
    this.dynamoDbClient = dynamoDbClient;
    this.paymentTable = paymentTable;
    this.outboxTable = outboxTable;
    this.validator = validator;
  }

  public Optional<Payment> findById(String paymentId) {
    validator.validGetPaymentWithVerById(paymentId);

    Map<String, AttributeValue> item =
        dynamoDbClient
            .getItem(g -> g.tableName(paymentTable).key(PaymentRepositorySupport.pk(paymentId)))
            .item();

    if (item == null || item.isEmpty()) {
      return Optional.empty();
    }
    return Optional.of(PaymentItemMapper.toDomain(item));
  }

  public Payment markRefundingAndPutOutbox(MarkRefundPaymentCommand command) {
    if (outboxTable == null || outboxTable.isBlank()) {
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_TABLE, " (outboxTable)");
    }

    final Instant now = command.getNow();
    validator.validMarkRefunding(command, now);

    Payment before =
        findById(command.getId())
            .orElseThrow(() -> new PaymentCustomException(PaymentExceptionCode.NOT_FOUND));

    var values = attributeValues(command.getVer(), command.getPaymentKeyId(), command.getRefundReason(), now);
    String update = PaymentOutboundDdbExpressions.UPDATE_MARK_REFUNDING;
    if (command.getRefundAmount() != null) {
      if (command.getRefundAmount() <= 0 || before.getAmount() == null
          || before.getAmount().compareTo(java.math.BigDecimal.valueOf(command.getRefundAmount())) < 0)
        throw new IllegalArgumentException("Refund amount is outside the original payment amount");
      values.put(":requestedRefundAmount", n(command.getRefundAmount()));
      update += ", requestedRefundAmount = :requestedRefundAmount";
    }
    Update updatePayment =
        Update.builder()
            .tableName(paymentTable)
            .key(PaymentRepositorySupport.pk(command.getId()))
            .updateExpression(update)
            .conditionExpression(PaymentOutboundDdbExpressions.CONDITION_MARK_REFUNDING)
            .expressionAttributeNames(attributeNames())
            .expressionAttributeValues(values)
            .build();

    Put putOutbox =
        Put.builder()
            .tableName(outboxTable)
            .item(toRefundRequestedOutboxItem(before, now, command.getPaymentKeyId()))
            .conditionExpression(PaymentOutboundOutboxDdbConstants.CONDITION_ID_NOT_EXISTS)
            .expressionAttributeNames(
                Map.of(
                    PaymentOutboundOutboxDdbConstants.NAME_ID,
                    PaymentOutboundOutboxDdbConstants.FIELD_ID))
            .build();

    try {
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder().update(updatePayment).build(),
                  TransactWriteItem.builder().put(putOutbox).build())
              .build());
      return findById(command.getId())
          .orElseThrow(() -> new PaymentCustomException(PaymentExceptionCode.NOT_FOUND));
    } catch (ConditionalCheckFailedException | TransactionCanceledException e) {
      throw new PaymentCustomException(PaymentExceptionCode.CONFLICT);
    }
  }

  private static Map<String, String> attributeNames() {
    Map<String, String> names = new HashMap<>();
    names.put(PaymentOutboundDdbTokens.NAME_ID, PaymentDdbSchema.FIELD_ID);
    names.put(PaymentOutboundDdbTokens.NAME_STATUS, PaymentDdbSchema.FIELD_STATUS);
    names.put(PaymentOutboundDdbTokens.NAME_REFUND_STATUS, PaymentDdbSchema.FIELD_REFUND_STATUS);
    names.put(PaymentOutboundDdbTokens.NAME_VER, PaymentDdbSchema.FIELD_VER);
    names.put(PaymentOutboundDdbTokens.NAME_UPDATED_AT, PaymentDdbSchema.FIELD_UPDATED_AT);
    names.put(
        PaymentOutboundDdbTokens.NAME_REFUND_REQUESTED_AT,
        PaymentDdbSchema.FIELD_REFUND_REQUESTED_AT);
    names.put(
        PaymentOutboundDdbTokens.NAME_PAYMENT_INTENT_ID, PaymentDdbSchema.FIELD_PAYMENT_INTENT_ID);
    names.put(PaymentOutboundDdbTokens.NAME_REFUND_REASON, PaymentDdbSchema.FIELD_REFUND_REASON);
    return names;
  }

  private static Map<String, AttributeValue> attributeValues(
      long expectedVer, String updatedIntentKey, String refundReason, Instant now) {
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(
        PaymentOutboundDdbTokens.VALUE_REFUNDING_STATUS,
        AttributeValue.fromS(RefundStatus.REFUNDING.getCode()));
    values.put(
        PaymentOutboundDdbTokens.VALUE_PAYMENT_REFUNDING_STATUS,
        AttributeValue.fromS(PaymentStatus.REFUNDING.getCode()));
    values.put(
        PaymentOutboundDdbTokens.VALUE_SUCCEEDED_STATUS,
        AttributeValue.fromS(PaymentStatus.SUCCEEDED.getCode()));
    values.put(
        PaymentOutboundDdbTokens.VALUE_REFUND_NONE_STATUS,
        AttributeValue.fromS(RefundStatus.NONE.getCode()));
    values.put(
        PaymentOutboundDdbTokens.VALUE_EXPECTED_VER,
        AttributeValue.fromN(Long.toString(expectedVer)));
    values.put(
        PaymentOutboundDdbTokens.VALUE_PAYMENT_INTENT_ID, AttributeValue.fromS(updatedIntentKey));
    values.put(PaymentOutboundDdbTokens.VALUE_REFUND_REASON, AttributeValue.fromS(refundReason));
    values.put(PaymentOutboundDdbTokens.VALUE_VER_INCREMENT, AttributeValue.fromN("1"));
    values.put(
        PaymentOutboundDdbTokens.VALUE_NOW,
        AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    return values;
  }

  private static Map<String, AttributeValue> toRefundRequestedOutboxItem(
      Payment payment, Instant now, String idempotencyKey) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(PaymentOutboundOutboxDdbConstants.FIELD_ID, s("payment-outbox-" + UUID.randomUUID()));
    item.put(
        PaymentOutboundOutboxDdbConstants.FIELD_EVENT_TYPE,
        s(PaymentOutboundOutboxDdbConstants.EVENT_TYPE_PAYMENT_REFUND_REQUESTED));
    item.put(
        PaymentOutboundOutboxDdbConstants.FIELD_STATUS,
        s(PaymentOutboundOutboxDdbConstants.STATUS_PENDING));
    item.put(PaymentOutboundOutboxDdbConstants.FIELD_PAYMENT_ID, s(payment.getId()));
    item.put(PaymentOutboundOutboxDdbConstants.FIELD_TARGET_TYPE, s(targetTypeCode(payment)));
    item.put(PaymentOutboundOutboxDdbConstants.FIELD_TARGET_ID, s(payment.getTargetItemId()));
    item.put(PaymentOutboundOutboxDdbConstants.FIELD_ORDER_ID, s(orderId(payment)));
    item.put(PaymentOutboundOutboxDdbConstants.FIELD_ORDERED_SUB, s(payment.getSub()));
    item.put(PaymentOutboundOutboxDdbConstants.FIELD_IDEMPOTENCY_KEY, s(idempotencyKey));
    item.put(PaymentOutboundOutboxDdbConstants.FIELD_CREATED_AT, n(now.toEpochMilli()));
    item.put(PaymentOutboundOutboxDdbConstants.FIELD_UPDATED_AT, n(now.toEpochMilli()));
    item.put(PaymentOutboundOutboxDdbConstants.FIELD_VER, n(0L));
    return item;
  }

  private static String targetTypeCode(Payment payment) {
    PaymentItemTargetType targetType = payment.getItemTargetType();
    return targetType == null ? PaymentItemTargetType.PRODUCT.getCode() : targetType.getCode();
  }

  private static String orderId(Payment payment) {
    if (payment.getTargetId() != null && !payment.getTargetId().isBlank()) {
      return payment.getTargetId();
    }
    String paymentId = payment.getId();
    return paymentId != null && paymentId.startsWith("ORDER#")
        ? paymentId.substring("ORDER#".length())
        : paymentId;
  }

  private static AttributeValue s(String value) {
    return AttributeValue.fromS(value == null ? "" : value);
  }

  private static AttributeValue n(Long value) {
    return AttributeValue.fromN(Long.toString(value));
  }
}

package com.memecommerce.payment.infra.export.repository;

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
import com.memecommerce.payment.infra.export.validator.PaymentOutboundValidator;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.Update;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class PaymentDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final String outboxTable;
  private final String alternateTable;
  private final String alternateOutbox;
  private final PaymentOutboundValidator validator;

  public PaymentDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String table, PaymentOutboundValidator validator) {
    this(dynamoDbClient, table, null, validator);
  }

  public PaymentDdbAdapterV1(
      DynamoDbClient dynamoDbClient,
      String table,
      String outboxTable,
      PaymentOutboundValidator validator) {
    this(dynamoDbClient, table, outboxTable, validator, null, null);
  }

  public PaymentDdbAdapterV1(
      DynamoDbClient dynamoDbClient,
      String table,
      String outboxTable,
      PaymentOutboundValidator validator,
      String alternateTable,
      String alternateOutbox) {
    this.alternateTable = alternateTable;
    this.alternateOutbox = alternateOutbox;
    this.dynamoDbClient = dynamoDbClient;
    this.table = table;
    this.outboxTable = outboxTable;
    this.validator = validator;
  }

  public Optional<Payment> getPaymentWithVerById(String PRODUCTId) {
    validator.validGetPaymentWithVerById(PRODUCTId);
    return findById(PRODUCTId);
  }

  public Optional<Payment> findById(String paymentId) {
    validator.validGetPaymentWithVerById(paymentId);

    Map<String, AttributeValue> item =
        dynamoDbClient
            .getItem(
                g ->
                    g.tableName(resolveTable(paymentId))
                        .key(PaymentRepositorySupport.pk(paymentId))
                        .consistentRead(true))
            .item();

    if (item == null || item.isEmpty()) {
      return Optional.empty();
    }
    return Optional.of(PaymentItemMapper.toDomain(item));
  }

  public Payment markRefunding(
      String paymentId,
      long expectedVer,
      Instant now,
      String updatedIntentKey,
      String refundReason) {
    validator.validMarkRefunding(paymentId, now);

    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(resolveTable(paymentId))
            .key(PaymentRepositorySupport.pk(paymentId))
            .updateExpression(PaymentOutboundDdbExpressions.UPDATE_MARK_REFUNDING)
            .conditionExpression(PaymentOutboundDdbExpressions.CONDITION_MARK_REFUNDING)
            .expressionAttributeNames(attributeNames())
            .expressionAttributeValues(
                attributeValues(expectedVer, updatedIntentKey, refundReason, now))
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return PaymentItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException ccfe) {
      throw new PaymentCustomException(PaymentExceptionCode.CONFLICT);
    }
  }

  public Payment markRefundingAndPutOutbox(
      String paymentId,
      long expectedVer,
      Instant now,
      String updatedIntentKey,
      String refundReason) {
    if (outboxTable == null || outboxTable.isBlank()) {
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_TABLE, " (outboxTable)");
    }

    validator.validMarkRefunding(paymentId, now);

    Payment before =
        findById(paymentId)
            .orElseThrow(() -> new PaymentCustomException(PaymentExceptionCode.NOT_FOUND));

    Update updatePayment =
        Update.builder()
            .tableName(resolveTable(paymentId))
            .key(PaymentRepositorySupport.pk(paymentId))
            .updateExpression(PaymentOutboundDdbExpressions.UPDATE_MARK_REFUNDING)
            .conditionExpression(PaymentOutboundDdbExpressions.CONDITION_MARK_REFUNDING)
            .expressionAttributeNames(attributeNames())
            .expressionAttributeValues(
                attributeValues(expectedVer, updatedIntentKey, refundReason, now))
            .build();

    Put putOutbox =
        Put.builder()
            .tableName(resolveTable(paymentId).equals(table) ? outboxTable : alternateOutbox)
            .item(toRefundRequestedOutboxItem(before, now, updatedIntentKey))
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
      return findById(paymentId)
          .orElseThrow(() -> new PaymentCustomException(PaymentExceptionCode.NOT_FOUND));
    } catch (ConditionalCheckFailedException | TransactionCanceledException e) {
      throw new PaymentCustomException(PaymentExceptionCode.CONFLICT);
    }
  }

  private String resolveTable(String paymentId) {
    if (alternateTable == null || alternateTable.isBlank() || alternateTable.equals(table))
      return table;
    var current =
        dynamoDbClient
            .getItem(
                software.amazon.awssdk.services.dynamodb.model.GetItemRequest.builder()
                    .tableName(table)
                    .key(PaymentRepositorySupport.pk(paymentId))
                    .consistentRead(true)
                    .build())
            .item();
    if (!current.isEmpty()) return table;
    var alternate =
        dynamoDbClient
            .getItem(
                software.amazon.awssdk.services.dynamodb.model.GetItemRequest.builder()
                    .tableName(alternateTable)
                    .key(PaymentRepositorySupport.pk(paymentId))
                    .consistentRead(true)
                    .build())
            .item();
    return alternate.isEmpty() ? table : alternateTable;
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

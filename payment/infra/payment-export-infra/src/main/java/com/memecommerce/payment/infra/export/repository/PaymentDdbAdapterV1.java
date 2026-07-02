package com.memecommerce.payment.infra.export.repository;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentStatus;
import com.memecommerce.payment.domain.entity.PaymentItemTargetType;
import com.memecommerce.payment.domain.entity.RefundStatus;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.infra.constants.PaymentOutboundDdbTokens;
import com.memecommerce.payment.infra.ddb.mapper.PaymentItemMapper;
import com.memecommerce.payment.infra.ddb.schema.PaymentDdbSchema;
import com.memecommerce.payment.infra.ddb.support.PaymentRepositorySupport;
import com.memecommerce.payment.infra.export.constants.PaymentOutboundDdbExpressions;
import com.memecommerce.payment.infra.export.validator.PaymentOutboundValidator;
import com.memecommerce.payment.port.export.usecase.command.MarkRefundPaymentCommand;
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
  private static final String OUTBOX_FIELD_ID = "id";
  private static final String OUTBOX_FIELD_EVENT_TYPE = "eventType";
  private static final String OUTBOX_FIELD_STATUS = "status";
  private static final String OUTBOX_FIELD_PAYMENT_ID = "paymentId";
  private static final String OUTBOX_FIELD_TARGET_TYPE = "targetType";
  private static final String OUTBOX_FIELD_TARGET_ID = "targetId";
  private static final String OUTBOX_FIELD_PRODUCT_ID = "PRODUCTId";
  private static final String OUTBOX_FIELD_CREATED_AT = "createdAt";
  private static final String OUTBOX_FIELD_UPDATED_AT = "updatedAt";
  private static final String OUTBOX_FIELD_VER = "ver";
  private static final String OUTBOX_NAME_ID = "#id";
  private static final String OUTBOX_CONDITION_ID_NOT_EXISTS =
      "attribute_not_exists(" + OUTBOX_NAME_ID + ")";
  private static final String PAYMENT_REFUND_REQUESTED = "PAYMENT_REFUND_REQUESTED";
  private static final String OUTBOX_PENDING = "PENDING";

  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final String outboxTable;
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
    this.dynamoDbClient = dynamoDbClient;
    this.table = table;
    this.outboxTable = outboxTable;
    this.validator = validator;
  }

  public Optional<Payment> getPaymentWithVerById(String PRODUCTId) {
    return Optional.ofNullable(null);
//    validator.validGetPaymentWithVerById(PRODUCTId);
//    return getByPaymentId(PaymentTargetType.paymentId(PaymentTargetType.PRODUCT, PRODUCTId))
//        .or(() -> getByPaymentId(PRODUCTId));
  }

  public Optional<Payment> findById(String paymentId) {
    validator.validGetPaymentWithVerById(paymentId);

    Map<String, AttributeValue> item = dynamoDbClient.getItem(g -> g
            .tableName(table)
            .key(PaymentRepositorySupport.pk(paymentId)))
        .item();

    if (item == null || item.isEmpty()) {
      return Optional.empty();
    }
    return Optional.of(PaymentItemMapper.toDomain(item));
  }

  public Payment markRefunding(MarkRefundPaymentCommand command) {
    final long expectedVer = command.getVer();
    final Instant now = command.getNow();
    final String updatedIntentKey = command.getPaymentKeyId();

    validator.validMarkRefunding(command, now);

    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(PaymentRepositorySupport.pk(command.getId()))
            .updateExpression(PaymentOutboundDdbExpressions.UPDATE_MARK_REFUNDING)
            .conditionExpression(PaymentOutboundDdbExpressions.CONDITION_MARK_REFUNDING)
            .expressionAttributeNames(attributeNames())
            .expressionAttributeValues(
                attributeValues(expectedVer, updatedIntentKey, command.getRefundReason(), now))
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return PaymentItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException ccfe) {
      throw new PaymentCustomException(PaymentExceptionCode.CONFLICT);
    }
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

    Update updatePayment =
        Update.builder()
            .tableName(table)
            .key(PaymentRepositorySupport.pk(command.getId()))
            .updateExpression(PaymentOutboundDdbExpressions.UPDATE_MARK_REFUNDING)
            .conditionExpression(PaymentOutboundDdbExpressions.CONDITION_MARK_REFUNDING)
            .expressionAttributeNames(attributeNames())
            .expressionAttributeValues(
                attributeValues(
                    command.getVer(),
                    command.getPaymentKeyId(),
                    command.getRefundReason(),
                    now))
            .build();

    Put putOutbox =
        Put.builder()
            .tableName(outboxTable)
            .item(toRefundRequestedOutboxItem(before, now))
            .conditionExpression(OUTBOX_CONDITION_ID_NOT_EXISTS)
            .expressionAttributeNames(Map.of(OUTBOX_NAME_ID, OUTBOX_FIELD_ID))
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
        PaymentOutboundDdbTokens.NAME_PAYMENT_INTENT_ID,
        PaymentDdbSchema.FIELD_PAYMENT_INTENT_ID);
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
        PaymentOutboundDdbTokens.VALUE_PENDING_STATUS,
        AttributeValue.fromS(PaymentStatus.PENDING.getCode()));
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
        PaymentOutboundDdbTokens.VALUE_PAYMENT_INTENT_ID,
        AttributeValue.fromS(updatedIntentKey));
    values.put(
        PaymentOutboundDdbTokens.VALUE_REFUND_REASON,
        AttributeValue.fromS(refundReason));
    values.put(PaymentOutboundDdbTokens.VALUE_VER_INCREMENT, AttributeValue.fromN("1"));
    values.put(
        PaymentOutboundDdbTokens.VALUE_NOW,
        AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    return values;
  }

  private static Map<String, AttributeValue> toRefundRequestedOutboxItem(
      Payment payment, Instant now) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(OUTBOX_FIELD_ID, s("payment-outbox-" + UUID.randomUUID()));
    item.put(OUTBOX_FIELD_EVENT_TYPE, s(PAYMENT_REFUND_REQUESTED));
    item.put(OUTBOX_FIELD_STATUS, s(OUTBOX_PENDING));
    item.put(OUTBOX_FIELD_PAYMENT_ID, s(payment.getId()));
    item.put(OUTBOX_FIELD_TARGET_TYPE, s(targetTypeCode(payment)));
    item.put(OUTBOX_FIELD_TARGET_ID, s(payment.getTargetItemId()));
    item.put(OUTBOX_FIELD_PRODUCT_ID, s(payment.getTargetId()));
    item.put(OUTBOX_FIELD_CREATED_AT, n(now.toEpochMilli()));
    item.put(OUTBOX_FIELD_UPDATED_AT, n(now.toEpochMilli()));
    item.put(OUTBOX_FIELD_VER, n(0L));
    return item;
  }

  private static String targetTypeCode(Payment payment) {
    PaymentItemTargetType targetType = payment.getItemTargetType();
    return targetType == null ? PaymentItemTargetType.PRODUCT.getCode() : targetType.getCode();
  }

  private static AttributeValue s(String value) {
    return AttributeValue.fromS(value == null ? "" : value);
  }

  private static AttributeValue n(Long value) {
    return AttributeValue.fromN(Long.toString(value));
  }
}

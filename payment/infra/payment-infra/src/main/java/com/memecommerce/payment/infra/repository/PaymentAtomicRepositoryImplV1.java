package com.memecommerce.payment.infra.repository;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentStatus;
import com.memecommerce.payment.domain.entity.RefundStatus;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.infra.constants.PaymentDdbExpressions;
import com.memecommerce.payment.infra.constants.PaymentDdbTokens;
import com.memecommerce.payment.infra.ddb.mapper.PaymentItemMapper;
import com.memecommerce.payment.infra.ddb.schema.PaymentDdbSchema;
import com.memecommerce.payment.infra.ddb.support.PaymentRepositorySupport;
import com.memecommerce.payment.infra.mapper.PaymentRecordMapper;
import com.memecommerce.payment.infra.validator.PaymentValidator;
import com.memecommerce.payment.port.repository.PaymentAtomicRepositoryV1;
import com.memecommerce.payment.port.usecase.command.MarkRefundPaymentCommand;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class PaymentAtomicRepositoryImplV1 implements PaymentAtomicRepositoryV1 {
  private final String table;
  private final DynamoDbClient dynamoDbClient;
  private final PaymentValidator validator;

  public PaymentAtomicRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String table, PaymentValidator validator) {
    this.dynamoDbClient = PaymentRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = PaymentRepositorySupport.requireTable(table);
    this.validator = validator;
  }

  @Override
  public void create(Payment payment) {
    validator.validCreate(payment);

    PutItemRequest request = PutItemRequest.builder()
        .tableName(table)
        .item(PaymentRecordMapper.toItem(payment))
        .conditionExpression(PaymentDdbExpressions.CONDITION_ID_NOT_EXISTS)
        .expressionAttributeNames(
            Map.of(PaymentDdbTokens.NAME_ID, PaymentDdbSchema.FIELD_ID))
        .build();

    try {
      dynamoDbClient.putItem(request);
    } catch (ConditionalCheckFailedException ccfe) {
      throw new PaymentCustomException(PaymentExceptionCode.CONFLICT);
    }
  }

  @Override
  public Payment markRefunding(MarkRefundPaymentCommand command) {
    final String id = command.getId();
    final long expectedVer = command.getVer();
    final Instant now = command.getNow();
    final String updatedIntentKey = command.getPaymentKeyId();

    validator.validMarkRefunding(id, now);

    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(pk(id))
            .updateExpression(PaymentDdbExpressions.UPDATE_MARK_REFUNDING)
            .conditionExpression(PaymentDdbExpressions.CONDITION_MARK_REFUNDING)
            .expressionAttributeNames(attributeNames())
            .expressionAttributeValues(attributeValues(expectedVer, updatedIntentKey, now))
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return PaymentItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException ccfe) {
      throw new PaymentCustomException(PaymentExceptionCode.CONFLICT);
    }
  }

  private Map<String, AttributeValue> pk(String id) {
    Map<String, AttributeValue> key = new HashMap<>();
    key.put(PaymentDdbSchema.FIELD_ID, AttributeValue.fromS(id));
    return key;
  }

  private static Map<String, String> attributeNames() {
    Map<String, String> names = new HashMap<>();
    names.put(PaymentDdbTokens.NAME_ID, PaymentDdbSchema.FIELD_ID);
    names.put(PaymentDdbTokens.NAME_STATUS, PaymentDdbSchema.FIELD_STATUS);
    names.put(PaymentDdbTokens.NAME_REFUND_STATUS, PaymentDdbSchema.FIELD_REFUND_STATUS);
    names.put(PaymentDdbTokens.NAME_VER, PaymentDdbSchema.FIELD_VER);
    names.put(PaymentDdbTokens.NAME_UPDATED_AT, PaymentDdbSchema.FIELD_UPDATED_AT);
    names.put(
        PaymentDdbTokens.NAME_REFUND_REQUESTED_AT,
        PaymentDdbSchema.FIELD_REFUND_REQUESTED_AT);
    names.put(
        PaymentDdbTokens.NAME_PAYMENT_INTENT_ID,
        PaymentDdbSchema.FIELD_PAYMENT_INTENT_ID);
    return names;
  }

  private static Map<String, AttributeValue> attributeValues(
      long expectedVer, String updatedIntentKey, Instant now) {
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(
        PaymentDdbTokens.VALUE_REFUNDING_STATUS,
        AttributeValue.fromS(RefundStatus.REFUNDING.getCode()));
    values.put(
        PaymentDdbTokens.VALUE_PAYMENT_REFUNDING_STATUS,
        AttributeValue.fromS(PaymentStatus.REFUNDING.getCode()));
    values.put(
        PaymentDdbTokens.VALUE_PENDING_STATUS,
        AttributeValue.fromS(PaymentStatus.PENDING.getCode()));
    values.put(
        PaymentDdbTokens.VALUE_SUCCEEDED_STATUS,
        AttributeValue.fromS(PaymentStatus.SUCCEEDED.getCode()));
    values.put(
        PaymentDdbTokens.VALUE_REFUND_NONE_STATUS,
        AttributeValue.fromS(RefundStatus.NONE.getCode()));
    values.put(
        PaymentDdbTokens.VALUE_EXPECTED_VER,
        AttributeValue.fromN(Long.toString(expectedVer)));
    values.put(
        PaymentDdbTokens.VALUE_PAYMENT_INTENT_ID,
        AttributeValue.fromS(updatedIntentKey));
    values.put(PaymentDdbTokens.VALUE_VER_INCREMENT, AttributeValue.fromN("1"));
    values.put(
        PaymentDdbTokens.VALUE_NOW,
        AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    return values;
  }

}

package com.memecommerce.payment.infra.repository;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentStatus;
import com.memecommerce.payment.domain.entity.RefundStatus;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.infra.constants.PaymentDdbConstants;
import com.memecommerce.payment.infra.mapper.PaymentItemMapper;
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
    this.dynamoDbClient = dynamoDbClient;
    this.table = table;
    this.validator = validator;
  }

  @Override
  public void create(Payment payment) {
    // 1) 결제 검증
    validator.validCreate(payment);

    // 2) DDB Put 요청 조립
    PutItemRequest request = PutItemRequest.builder()
        .tableName(table)
        .item(PaymentRecordMapper.toItem(payment))
        .conditionExpression(PaymentDdbConstants.CONDITION_ID_NOT_EXISTS)
        .expressionAttributeNames(
            Map.of(PaymentDdbConstants.NAME_ID, PaymentDdbConstants.FIELD_ID))
        .build();

    try {
      // 3) 실제 DDB PutItem 요청
      dynamoDbClient.putItem(request);
    } catch (ConditionalCheckFailedException ccfe) {
      throw new PaymentCustomException(PaymentExceptionCode.CONFLICT);
    }
  }

  @Override
  public Payment markRefunding(MarkRefundPaymentCommand command) {
    // 0) 상수 선언
    final String id = command.getId();
    final long expectedVer = command.getVer();
    final Instant now = command.getNow();
    final String updatedIntentKey = command.getPaymentKeyId();

    // 1) MarkRefund 검증
    validator.validMarkRefunding(id, now);

    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(pk(id))
            .updateExpression(PaymentDdbConstants.UPDATE_MARK_REFUNDING)
            .conditionExpression(PaymentDdbConstants.CONDITION_MARK_REFUNDING)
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
    key.put(PaymentDdbConstants.FIELD_ID, AttributeValue.fromS(id));
    return key;
  }

  private static Map<String, String> attributeNames() {
    Map<String, String> names = new HashMap<>();
    names.put(PaymentDdbConstants.NAME_ID, PaymentDdbConstants.FIELD_ID);
    names.put(PaymentDdbConstants.NAME_STATUS, PaymentDdbConstants.FIELD_STATUS);
    names.put(PaymentDdbConstants.NAME_REFUND_STATUS, PaymentDdbConstants.FIELD_REFUND_STATUS);
    names.put(PaymentDdbConstants.NAME_VER, PaymentDdbConstants.FIELD_VER);
    names.put(PaymentDdbConstants.NAME_UPDATED_AT, PaymentDdbConstants.FIELD_UPDATED_AT);
    names.put(
        PaymentDdbConstants.NAME_REFUND_REQUESTED_AT,
        PaymentDdbConstants.FIELD_REFUND_REQUESTED_AT);
    names.put(
        PaymentDdbConstants.NAME_PAYMENT_INTENT_ID,
        PaymentDdbConstants.FIELD_PAYMENT_INTENT_ID);
    return names;
  }

  private static Map<String, AttributeValue> attributeValues(
      long expectedVer, String updatedIntentKey, Instant now) {
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(
        PaymentDdbConstants.VALUE_REFUNDING_STATUS,
        AttributeValue.fromS(RefundStatus.REFUNDING.getCode()));
    values.put(
        PaymentDdbConstants.VALUE_PAYMENT_REFUNDING_STATUS,
        AttributeValue.fromS(PaymentStatus.REFUNDING.getCode()));
    values.put(
        PaymentDdbConstants.VALUE_PENDING_STATUS,
        AttributeValue.fromS(PaymentStatus.PENDING.getCode()));
    values.put(
        PaymentDdbConstants.VALUE_SUCCEEDED_STATUS,
        AttributeValue.fromS(PaymentStatus.SUCCEEDED.getCode()));
    values.put(
        PaymentDdbConstants.VALUE_REFUND_NONE_STATUS,
        AttributeValue.fromS(RefundStatus.NONE.getCode()));
    values.put(
        PaymentDdbConstants.VALUE_EXPECTED_VER,
        AttributeValue.fromN(Long.toString(expectedVer)));
    values.put(
        PaymentDdbConstants.VALUE_PAYMENT_INTENT_ID,
        AttributeValue.fromS(updatedIntentKey));
    values.put(PaymentDdbConstants.VALUE_VER_INCREMENT, AttributeValue.fromN("1"));
    values.put(
        PaymentDdbConstants.VALUE_NOW,
        AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    return values;
  }

}

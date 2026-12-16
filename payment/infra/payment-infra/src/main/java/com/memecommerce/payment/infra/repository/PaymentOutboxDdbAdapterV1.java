package com.memecommerce.payment.infra.repository;

import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.infra.constants.PaymentOutboxDdbConstants;
import com.memecommerce.payment.infra.mapper.PaymentOutboxItemMapper;
import com.memecommerce.payment.infra.outbox.PaymentOutboxStatus;
import com.memecommerce.payment.infra.validator.PaymentOutboxValidator;
import com.memecommerce.payment.port.usecase.query.PaymentOutboxQuery;
import com.memecommerce.payment.port.usecase.query.status.PaymentOutboxStatusPort;
import com.memecommerce.payment.port.usecase.result.PaymentOutboxResult;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class PaymentOutboxDdbAdapterV1 {

  private final String tableName;
  private final DynamoDbClient dynamoDbClient;
  private final PaymentOutboxValidator validator;

  public PaymentOutboxDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String outboxTable, PaymentOutboxValidator validator) {
    if (dynamoDbClient == null) {
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_ENH_DDB);
    }
    if (outboxTable == null || outboxTable.isBlank()) {
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_TABLE);
    }
    this.tableName = outboxTable;
    this.dynamoDbClient = dynamoDbClient;
    this.validator = validator;
  }

  public Optional<PaymentOutboxResult> getOrEmpty(String id) {
    validator.validId(id);

    Map<String, AttributeValue> item =
        dynamoDbClient
            .getItem(GetItemRequest.builder().tableName(tableName).key(pk(id)).consistentRead(true).build())
            .item();

    if (item == null || item.isEmpty()) {
      return Optional.empty();
    }

    return Optional.of(PaymentOutboxItemMapper.toOutbox(item));
  }

  public boolean markProcessingIfPending(PaymentOutboxQuery query, Instant now) {
    return updateStatusIfExpected(
        query, PaymentOutboxStatusPort.PENDING, PaymentOutboxStatusPort.PROCESSING, now);
  }

  public boolean markProcessedIfPending(PaymentOutboxQuery query, Instant now) {
    return updateStatusIfExpected(query, PaymentOutboxStatusPort.PENDING, PaymentOutboxStatusPort.PROCESSED, now);
  }

  public void claimWithLease(PaymentOutboxQuery query, com.memecommerce.common.contract.retry.RetryTask task, Instant now) {
    dynamoDbClient.updateItem(UpdateItemRequest.builder().tableName(tableName).key(pk(query.getId()))
        .conditionExpression("#st = :expected AND ver = :ver")
        .updateExpression("SET #st = :processing, leaseToken = :token, leaseUntil = :lease, updatedAt = :now ADD ver :one")
        .expressionAttributeNames(Map.of("#st", "status"))
        .expressionAttributeValues(Map.of(":expected", AttributeValue.fromS(query.getStatus().name()),
            ":ver", AttributeValue.fromN(Long.toString(query.getVer())), ":processing", AttributeValue.fromS("PROCESSING"),
            ":token", AttributeValue.fromS(task.getRetryState().getLeaseToken()),
            ":lease", AttributeValue.fromN(Long.toString(task.getRetryState().getLeaseUntil().toEpochMilli())),
            ":now", AttributeValue.fromN(Long.toString(now.toEpochMilli())), ":one", AttributeValue.fromN("1"))).build());
  }

  public void finishWithLease(String id, String token, String status, Instant now) {
    dynamoDbClient.updateItem(UpdateItemRequest.builder().tableName(tableName).key(pk(id))
        .conditionExpression("#st = :processing AND leaseToken = :token AND leaseUntil > :now")
        .updateExpression("SET #st = :next, updatedAt = :now ADD ver :one")
        .expressionAttributeNames(Map.of("#st", "status"))
        .expressionAttributeValues(Map.of(":processing", AttributeValue.fromS("PROCESSING"),
            ":token", AttributeValue.fromS(token), ":next", AttributeValue.fromS(status),
            ":now", AttributeValue.fromN(Long.toString(now.toEpochMilli())), ":one", AttributeValue.fromN("1"))).build());
  }

  public boolean markProcessedIfProcessing(PaymentOutboxQuery query, Instant now) {
    return updateStatusIfExpected(
        query, PaymentOutboxStatusPort.PROCESSING, PaymentOutboxStatusPort.PROCESSED, now);
  }

  public boolean markProcessingIfProcessed(PaymentOutboxQuery query, Instant now) {
    return updateStatusIfExpected(
        query, PaymentOutboxStatusPort.PROCESSED, PaymentOutboxStatusPort.PROCESSING, now);
  }

  public boolean markDoneIfProcessing(PaymentOutboxQuery query, Instant now) {
    return updateStatusIfExpected(
        query, PaymentOutboxStatusPort.PROCESSING, PaymentOutboxStatusPort.DONE, now);
  }

  public boolean markFailedIfProcessing(PaymentOutboxQuery query, Instant now) {
    return updateStatusIfExpected(
        query, PaymentOutboxStatusPort.PROCESSING, PaymentOutboxStatusPort.FAILED, now);
  }

  public boolean markFailedIfPending(PaymentOutboxQuery query, Instant now) {
    return updateStatusIfExpected(
        query, PaymentOutboxStatusPort.PENDING, PaymentOutboxStatusPort.FAILED, now);
  }

  public boolean markPendingIfProcessing(PaymentOutboxQuery query, Instant now) {
    return updateStatusIfExpected(
        query, PaymentOutboxStatusPort.PROCESSING, PaymentOutboxStatusPort.PENDING, now);
  }

  public boolean updateStatusIfExpected(
      PaymentOutboxQuery query,
      PaymentOutboxStatusPort expected,
      PaymentOutboxStatusPort toStatus,
      Instant now) {
    validator.validStatusUpdate(query, expected, toStatus, now);

    if (query.getStatus() != expected) return false;

    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(tableName)
            .key(pk(query.getId()))
            .updateExpression(PaymentOutboxDdbConstants.UPDATE_STATUS_AND_VERSION)
            .conditionExpression(PaymentOutboxDdbConstants.CONDITION_STATUS_AND_VERSION_MATCH)
            .expressionAttributeNames(
                Map.of(
                    PaymentOutboxDdbConstants.NAME_ID,
                    PaymentOutboxDdbConstants.FIELD_ID,
                    PaymentOutboxDdbConstants.NAME_STATUS,
                    PaymentOutboxDdbConstants.FIELD_STATUS,
                    PaymentOutboxDdbConstants.NAME_UPDATED_AT,
                    PaymentOutboxDdbConstants.FIELD_UPDATED_AT,
                    PaymentOutboxDdbConstants.NAME_VER,
                    PaymentOutboxDdbConstants.FIELD_VER))
            .expressionAttributeValues(
                Map.of(
                    PaymentOutboxDdbConstants.VALUE_TO_STATUS,
                    AttributeValue.fromS(PaymentOutboxStatus.toInfraStatus(toStatus).getCode()),
                    PaymentOutboxDdbConstants.VALUE_EXPECTED_STATUS,
                    AttributeValue.fromS(PaymentOutboxStatus.toInfraStatus(expected).getCode()),
                    PaymentOutboxDdbConstants.VALUE_EXPECTED_VER,
                    AttributeValue.fromN(Long.toString(query.getVer())),
                    PaymentOutboxDdbConstants.VALUE_NOW,
                    AttributeValue.fromN(Long.toString(now.toEpochMilli())),
                    PaymentOutboxDdbConstants.VALUE_VER_INCREMENT,
                    AttributeValue.fromN("1")))
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return response.hasAttributes();
    } catch (ConditionalCheckFailedException e) {
      return false;
    }
  }

  private static Map<String, AttributeValue> pk(String id) {
    return Map.of(PaymentOutboxDdbConstants.FIELD_ID, AttributeValue.fromS(id));
  }
}

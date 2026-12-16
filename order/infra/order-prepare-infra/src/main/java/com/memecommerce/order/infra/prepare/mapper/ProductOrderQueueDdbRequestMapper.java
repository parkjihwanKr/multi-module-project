package com.memecommerce.order.infra.prepare.mapper;

import com.memecommerce.order.contract.queue.QueuedProductOrder;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import java.time.Clock;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

/** DynamoDB 요청 구성 전용. IO와 업무 정책을 수행하지 않는다. */
public final class ProductOrderQueueDdbRequestMapper {
  private ProductOrderQueueDdbRequestMapper() {}

  public static AttributeValue s(String value) {
    return AttributeValue.fromS(value);
  }

  public static AttributeValue n(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }

  public static PutItemRequest buildEnqueuePutItem(
      String configuredTable,
      QueuedProductOrder order,
      String fingerprint,
      Clock configuredClock) {
    return PutItemRequest.builder()
              .tableName(configuredTable)
              .item(
                  Map.of(
                      OrderDdbSchema.FIELD_REQUEST_ID,
                      s(order.requestId()),
                      OrderDdbSchema.FIELD_ORDERED_SUB,
                      s(order.orderedSub()),
                      OrderDdbSchema.FIELD_PRODUCT_ID,
                      s(order.productId()),
                      OrderDdbSchema.FIELD_FINGERPRINT,
                      s(fingerprint),
                      OrderDdbSchema.FIELD_STATUS,
                      s("SUBMITTING"),
                      OrderDdbSchema.FIELD_TTL,
                      n(configuredClock.instant().plusSeconds(604800).getEpochSecond())))
              .conditionExpression(OrderDdbExpressions.CONDITION_CREATE_PUT)
              .build();
  }

  public static UpdateItemRequest buildEnqueueUpdateItem(
      String configuredTable,
      QueuedProductOrder order) {
    return UpdateItemRequest.builder()
              .tableName(configuredTable)
              .key(Map.of(OrderDdbSchema.FIELD_REQUEST_ID, s(order.requestId())))
              .conditionExpression(OrderDdbExpressions.CONDITION_ENQUEUE)
              .updateExpression(OrderDdbExpressions.UPDATE_ENQUEUE)
              .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS))
              .expressionAttributeValues(
                  Map.of(OrderDdbTokens.VALUE_FAILED, s("PUBLISH_FAILED"), OrderDdbTokens.VALUE_SUBMITTING, s("SUBMITTING")))
              .build();
  }

  public static UpdateItemRequest buildEnqueueUpdateItem2(
      String configuredTable,
      QueuedProductOrder order) {
    return UpdateItemRequest.builder()
                .tableName(configuredTable)
                .key(Map.of(OrderDdbSchema.FIELD_REQUEST_ID, s(order.requestId())))
                .conditionExpression(OrderDdbExpressions.CONDITION_ENQUEUE_2)
                .updateExpression(OrderDdbExpressions.UPDATE_ENQUEUE_2)
                .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS))
                .expressionAttributeValues(
                    Map.of(OrderDdbTokens.VALUE_SUBMITTING, s("SUBMITTING"), OrderDdbTokens.VALUE_FAILED, s("PUBLISH_FAILED")))
                .build();
  }

  public static UpdateItemRequest buildEnqueueUpdateItem3(
      String configuredTable,
      QueuedProductOrder order) {
    return UpdateItemRequest.builder()
              .tableName(configuredTable)
              .key(Map.of(OrderDdbSchema.FIELD_REQUEST_ID, s(order.requestId())))
              .conditionExpression(OrderDdbExpressions.CONDITION_ENQUEUE_2)
              .updateExpression(OrderDdbExpressions.UPDATE_ENQUEUE_3)
              .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS))
              .expressionAttributeValues(
                  Map.of(OrderDdbTokens.VALUE_SUBMITTING, s("SUBMITTING"), OrderDdbTokens.VALUE_QUEUED, s("QUEUED")))
              .build();
  }

  public static TransactWriteItemsRequest buildEnqueueDurablyTransactWriteItems(
      String configuredTable,
      QueuedProductOrder order,
      String fingerprint,
      Clock configuredClock,
      Put retryPut) {
    return TransactWriteItemsRequest.builder().transactItems(
          TransactWriteItem.builder().put(Put.builder()
              .tableName(configuredTable).item(Map.of(OrderDdbSchema.FIELD_REQUEST_ID, s(order.requestId()), OrderDdbSchema.FIELD_ORDERED_SUB, s(order.orderedSub()),
                  OrderDdbSchema.FIELD_PRODUCT_ID, s(order.productId()), OrderDdbSchema.FIELD_FINGERPRINT, s(fingerprint), OrderDdbSchema.FIELD_STATUS, s("SUBMITTING"),
                  OrderDdbSchema.FIELD_TTL, n(configuredClock.instant().plusSeconds(604800).getEpochSecond())))
              .conditionExpression(OrderDdbExpressions.CONDITION_CREATE_PUT).build()).build(),
          TransactWriteItem.builder().put(retryPut).build()).build();
  }

  public static UpdateItemRequest buildEnqueueDurablyUpdateItem(
      String configuredTable,
      QueuedProductOrder order) {
    return UpdateItemRequest.builder().tableName(configuredTable).key(Map.of(OrderDdbSchema.FIELD_REQUEST_ID, s(order.requestId())))
            .conditionExpression(OrderDdbExpressions.CONDITION_QUEUED)
            .updateExpression(OrderDdbExpressions.UPDATE_QUEUED).expressionAttributeNames(Map.of(OrderDdbTokens.NAME_ST, OrderDdbSchema.FIELD_STATUS))
            .expressionAttributeValues(Map.of(OrderDdbTokens.VALUE_SUCCESS, s("SUCCEEDED"), OrderDdbTokens.VALUE_FAILED, s("FAILED"), OrderDdbTokens.VALUE_QUEUED, s("QUEUED"))).build();
  }

  public static UpdateItemRequest buildUpdateResultUpdateItem(
      String configuredTable,
      String requestId,
      String next,
      String field,
      String orderedSub,
      String value) {
    return UpdateItemRequest.builder()
            .tableName(configuredTable)
            .key(Map.of(OrderDdbSchema.FIELD_REQUEST_ID, s(requestId)))
            .conditionExpression(OrderDdbExpressions.CONDITION_RESULT)
            .updateExpression(OrderDdbExpressions.UPDATE_RESULT + ("SUCCEEDED".equals(next) ? OrderDdbSchema.FIELD_ERROR_CODE : OrderDdbSchema.FIELD_ORDER_ID))
            .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS, OrderDdbTokens.NAME_RESULT, field))
            .expressionAttributeValues(
                Map.of(
                    OrderDdbTokens.VALUE_SUB,
                    s(orderedSub),
                    OrderDdbTokens.VALUE_NEXT,
                    s(next),
                    OrderDdbTokens.VALUE_SUCCESS,
                    s("SUCCEEDED"),
                    OrderDdbTokens.VALUE_VALUE_PREFIX,
                    s(value)))
            .build();
  }

  public static GetItemRequest buildReadGetItem(String configuredTable, String requestId) {
    return GetItemRequest.builder()
                .tableName(configuredTable)
                .key(Map.of(OrderDdbSchema.FIELD_REQUEST_ID, s(requestId)))
                .consistentRead(true)
                .build();
  }
}

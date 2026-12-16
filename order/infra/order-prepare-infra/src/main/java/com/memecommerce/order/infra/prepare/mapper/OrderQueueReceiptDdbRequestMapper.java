package com.memecommerce.order.infra.prepare.mapper;

import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.*;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

/** DynamoDB 요청 구성 전용. IO와 업무 정책을 수행하지 않는다. */
public final class OrderQueueReceiptDdbRequestMapper {
  private OrderQueueReceiptDdbRequestMapper() {}

  public static AttributeValue s(String value) { return AttributeValue.fromS(value); }

  public static Put buildCreatePut(
      String configuredTable,
      String requestId,
      String sub,
      String itemKey,
      String fingerprint,
      long ttl) {
    return Put.builder().tableName(configuredTable).item(Map.of(OrderDdbSchema.FIELD_REQUEST_ID, s(requestId),
        OrderDdbSchema.FIELD_ORDERED_SUB, s(sub), OrderDdbSchema.FIELD_ITEM_KEY, s(itemKey), OrderDdbSchema.FIELD_FINGERPRINT, s(fingerprint),
        OrderDdbSchema.FIELD_STATUS, s("SUBMITTING"), OrderDdbSchema.FIELD_TTL, AttributeValue.fromN(Long.toString(ttl))))
        .conditionExpression(OrderDdbExpressions.CONDITION_CREATE_PUT).build();
  }

  public static TransactWriteItemsRequest buildCreateTransactWriteItems(Put receipt, Put retryPut) {
    return TransactWriteItemsRequest.builder().transactItems(
        TransactWriteItem.builder().put(receipt).build(), TransactWriteItem.builder().put(retryPut).build()).build();
  }

  public static GetItemRequest buildGetGetItem(String configuredTable, String id) {
    return GetItemRequest.builder().tableName(configuredTable).key(Map.of(OrderDdbSchema.FIELD_REQUEST_ID, s(id)))
        .consistentRead(true).build();
  }

  public static UpdateItemRequest buildQueuedUpdateItem(String configuredTable, String id) {
    return UpdateItemRequest.builder().tableName(configuredTable).key(Map.of(OrderDdbSchema.FIELD_REQUEST_ID, s(id)))
          .conditionExpression(OrderDdbExpressions.CONDITION_QUEUED).updateExpression(OrderDdbExpressions.UPDATE_QUEUED)
          .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_ST, OrderDdbSchema.FIELD_STATUS))
          .expressionAttributeValues(Map.of(OrderDdbTokens.VALUE_SUCCESS, s("SUCCEEDED"), OrderDdbTokens.VALUE_FAILED, s("FAILED"), OrderDdbTokens.VALUE_QUEUED, s("QUEUED"))).build();
  }

  public static UpdateItemRequest buildResultUpdateItem(
      String configuredTable,
      String id,
      String next,
      String field,
      String sub,
      String value) {
    return UpdateItemRequest.builder().tableName(configuredTable).key(Map.of(OrderDdbSchema.FIELD_REQUEST_ID, s(id)))
        .conditionExpression(OrderDdbExpressions.CONDITION_RESULT)
        .updateExpression(OrderDdbExpressions.UPDATE_RESULT
            + ("SUCCEEDED".equals(next) ? OrderDdbSchema.FIELD_ERROR_CODE : OrderDdbSchema.FIELD_ORDER_ID))
        .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS, OrderDdbTokens.NAME_RESULT, field))
        .expressionAttributeValues(Map.of(OrderDdbTokens.VALUE_SUB, s(sub), OrderDdbTokens.VALUE_NEXT, s(next),
            OrderDdbTokens.VALUE_SUCCESS, s("SUCCEEDED"), OrderDdbTokens.VALUE_VALUE_PREFIX, s(value))).build();
  }
}

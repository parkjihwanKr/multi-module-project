package com.memecommerce.order.infra.prepare.mapper;

import com.memecommerce.order.domain.entity.OrderHistorySummary;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderSummary;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.constants.OrderIndexHint;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.port.service.prepare.usecase.command.DraftPrepareCommand;
import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValuesOnConditionCheckFailure;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.Update;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.n;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.s;

/** DynamoDB 요청 구성 전용. IO와 업무 정책을 수행하지 않는다. */
public final class PrepareOrderDdbRequestMapper {
  private PrepareOrderDdbRequestMapper() {}

  public static QueryRequest buildExistingOrderOptQuery(
      String configuredTable,
      String orderedSub,
      String targetId) {
    return QueryRequest.builder()
                .tableName(configuredTable)
                .indexName(OrderIndexHint.ORDERED_SUB_TARGET_ID_INDEX)
                .keyConditionExpression(OrderDdbExpressions.KEY_CONDITION_ORDERED_SUB_TARGET_ID)
                .expressionAttributeValues(
                    Map.of(
                        OrderDdbTokens.VALUE_ORDERED_SUB,
                        AttributeValue.fromS(orderedSub),
                        OrderDdbTokens.VALUE_TARGET_ID,
                        AttributeValue.fromS(targetId)))
                .limit(1)
                .build();
  }

  public static TransactWriteItemsRequest buildPrepareNewTransactWriteItems(
      String configuredTable,
      DraftPrepareCommand cmd,
      Instant now) {
    return TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder()
                      .put(PrepareOrderDdbRequestMapper.buildPrepareOrderPut(configuredTable, cmd, now))
                      .build(),
                  TransactWriteItem.builder()
                      .put(
                          PrepareOrderDdbRequestMapper.buildPrepareOrderHistorySummaryPut(
                              configuredTable, cmd, now))
                      .build(),
                  TransactWriteItem.builder()
                      .update(
                          PrepareOrderDdbRequestMapper.buildCreateOrderSummaryUpdate(
                              configuredTable,
                              cmd,
                              now))
                      .build())
              .build();
  }

  public static TransactWriteItemsRequest buildPrepareOverwriteTransactWriteItems(
      Update cancelOld,
      Put putNew,
      String configuredTable,
      DraftPrepareCommand cmd,
      Instant now) {
    return TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder().update(cancelOld).build(),
                  TransactWriteItem.builder().put(putNew).build(),
                  TransactWriteItem.builder()
                      .put(
                          PrepareOrderDdbRequestMapper.buildPrepareOrderHistorySummaryPut(
                              configuredTable, cmd, now))
                      .build(),
                  TransactWriteItem.builder()
                      .update(
                          PrepareOrderDdbRequestMapper.buildCreateOrderSummaryUpdate(
                              configuredTable,
                              cmd,
                              now))
                      .build())
              .build();
  }

  public static Put buildPrepareOrderPut(
      String orderTable, DraftPrepareCommand command, Instant now) {
    return Put.builder()
        .tableName(orderTable)
        .item(PrepareOrderItemMapper.orderItemForPrepare(command, now))
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_PK)
        .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_PK, OrderDdbSchema.FIELD_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static Put buildPrepareOrderHistorySummaryPut(
      String orderTable, DraftPrepareCommand command, Instant now) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(OrderDdbSchema.FIELD_ID, s(historySummaryId(command.getCurrentOrderId())));
    item.put(OrderDdbSchema.FIELD_ORDERED_SUB, s(command.getOrderedSub()));
    item.put(OrderDdbSchema.FIELD_ORDER_TYPE, s(command.getOrderType().getCode()));
    item.put(OrderDdbSchema.FIELD_TARGET_ID, s(command.getTargetId()));
    item.put(OrderDdbSchema.FIELD_ITEM_NAME, nullableString(command.getItemName()));
    item.put(
        OrderDdbSchema.FIELD_ITEM_COVER_IMAGE_KEY, nullableString(command.getItemCoverImageKey()));
    item.put(OrderDdbSchema.FIELD_STATUS, s(OrderStatus.PAYMENT_PENDING.getCode()));
    item.put(OrderDdbSchema.FIELD_TOTAL_PRICE, n(command.getTotalPrice()));
    item.put(OrderDdbSchema.FIELD_QUANTITY, n(command.getQuantity()));
    item.put(OrderDdbSchema.FIELD_CREATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbSchema.FIELD_UPDATED_AT, n(now.toEpochMilli()));

    return Put.builder()
        .tableName(orderTable)
        .item(item)
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_PK)
        .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_PK, OrderDdbSchema.FIELD_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static Update buildCreateOrderSummaryUpdate(
      String orderTable, DraftPrepareCommand command, Instant now) {
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(OrderDdbTokens.VALUE_SUB, s(command.getOrderedSub()));
    values.put(OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli()));
    values.put(OrderDdbTokens.VALUE_INITIAL_VER, n(0L));
    values.put(OrderDdbTokens.VALUE_VER_INCREMENT, n(1L));

    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(OrderSummary.idOf(command.getOrderedSub()))))
        .updateExpression(updateCreateOrderSummary(OrderDdbSchema.FIELD_PAYMENT_PENDING_COUNT))
        .expressionAttributeNames(
            namesForOrderSummaryFields(OrderDdbSchema.FIELD_PAYMENT_PENDING_COUNT))
        .expressionAttributeValues(values)
        .build();
  }

  public static Update buildPrepareReuseUpdate(
      String orderTable, DraftPrepareCommand command, Instant now) {
    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(command.getCurrentOrderId())))
        .updateExpression(OrderDdbExpressions.UPDATE_SET_PREPARE_REUSE)
        .conditionExpression(OrderDdbExpressions.CONDITION_PREPARE_REUSE_ALLOWED)
        .expressionAttributeNames(
            withVersionName(
                Map.ofEntries(
                    Map.entry(OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID),
                    Map.entry(OrderDdbTokens.NAME_ST, OrderDdbSchema.FIELD_STATUS),
                    Map.entry(
                        OrderDdbTokens.NAME_IDEMPOTENCY_KEY, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY),
                    Map.entry(
                        OrderDdbTokens.NAME_RECIPIENT_NAME, OrderDdbSchema.FIELD_RECIPIENT_NAME),
                    Map.entry(
                        OrderDdbTokens.NAME_RECIPIENT_PHONE,
                        OrderDdbSchema.FIELD_RECIPIENT_PHONE_NUMBER),
                    Map.entry(
                        OrderDdbTokens.NAME_RECIPIENT_ADDRESS,
                        OrderDdbSchema.FIELD_RECIPIENT_ADDRESS),
                    Map.entry(
                        OrderDdbTokens.NAME_SHIPPING_MEMO, OrderDdbSchema.FIELD_SHIPPING_MEMO),
                    Map.entry(OrderDdbTokens.NAME_QUANTITY, OrderDdbSchema.FIELD_QUANTITY),
                    Map.entry(OrderDdbTokens.NAME_PRICE, OrderDdbSchema.FIELD_PRICE),
                    Map.entry(OrderDdbTokens.NAME_TOTAL_PRICE, OrderDdbSchema.FIELD_TOTAL_PRICE),
                    Map.entry(
                        OrderDdbTokens.NAME_ITEM_OWNER_SUB, OrderDdbSchema.FIELD_ITEM_OWNER_SUB),
                    Map.entry(
                        OrderDdbTokens.NAME_ITEM_OWNER_NICKNAME,
                        OrderDdbSchema.FIELD_ITEM_OWNER_NICKNAME),
                    Map.entry(
                        OrderDdbTokens.NAME_ITEM_COVER_IMAGE_KEY,
                        OrderDdbSchema.FIELD_ITEM_COVER_IMAGE_KEY),
                    Map.entry(OrderDdbTokens.NAME_ITEM_NAME, OrderDdbSchema.FIELD_ITEM_NAME),
                    Map.entry(
                        OrderDdbTokens.NAME_ITEM_DESCRIPTION,
                        OrderDdbSchema.FIELD_ITEM_DESCRIPTION),
                    Map.entry(OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT))))
        .expressionAttributeValues(
            withVersionValues(
                Map.ofEntries(
                    Map.entry(
                        OrderDdbTokens.VALUE_PAYMENT_PENDING,
                        s(OrderStatus.PAYMENT_PENDING.getCode())),
                    Map.entry(OrderDdbTokens.VALUE_IDEMPOTENCY_KEY, s(command.getIdempotencyKey())),
                    Map.entry(OrderDdbTokens.VALUE_RECIPIENT_NAME, s(command.getRecipientName())),
                    Map.entry(
                        OrderDdbTokens.VALUE_RECIPIENT_PHONE, s(command.getRecipientPhoneNumber())),
                    Map.entry(
                        OrderDdbTokens.VALUE_RECIPIENT_ADDRESS, s(command.getRecipientAddress())),
                    Map.entry(
                        OrderDdbTokens.VALUE_SHIPPING_MEMO,
                        s(
                            command.getShippingMemo() == null
                                ? OrderDdbSchema.EMPTY
                                : command.getShippingMemo())),
                    Map.entry(OrderDdbTokens.VALUE_QUANTITY, n(command.getQuantity())),
                    Map.entry(OrderDdbTokens.VALUE_PRICE, n(command.getUnitPrice())),
                    Map.entry(OrderDdbTokens.VALUE_TOTAL_PRICE, n(command.getTotalPrice())),
                    Map.entry(OrderDdbTokens.VALUE_ITEM_OWNER_SUB, s(command.getItemOwnerSub())),
                    Map.entry(
                        OrderDdbTokens.VALUE_ITEM_OWNER_NICKNAME,
                        s(command.getItemOwnerNickname())),
                    Map.entry(
                        OrderDdbTokens.VALUE_ITEM_COVER_IMAGE_KEY,
                        s(command.getItemCoverImageKey())),
                    Map.entry(OrderDdbTokens.VALUE_ITEM_NAME, s(command.getItemName())),
                    Map.entry(
                        OrderDdbTokens.VALUE_ITEM_DESCRIPTION,
                        s(
                            command.getItemDescription() == null
                                ? OrderDdbSchema.EMPTY
                                : command.getItemDescription())),
                    Map.entry(OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli())))))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static Update buildPrepareOverwriteCancelUpdate(
      String orderTable, DraftPrepareCommand command, Instant now) {
    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(command.getPrevOrderId())))
        .updateExpression(OrderDdbExpressions.UPDATE_SET_PREPARE_OVERWRITE_CANCEL)
        .conditionExpression(OrderDdbExpressions.CONDITION_PREPARE_OVERWRITE_ALLOWED)
        .expressionAttributeNames(
            withVersionName(
                Map.of(
                    OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID,
                    OrderDdbTokens.NAME_ST, OrderDdbSchema.FIELD_STATUS,
                    OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT)))
        .expressionAttributeValues(
            withVersionValues(
                Map.of(
                    OrderDdbTokens.VALUE_PAYMENT_PENDING, s(OrderStatus.PAYMENT_PENDING.getCode()),
                    OrderDdbTokens.VALUE_CANCEL, s(OrderStatus.CANCELLED.getCode()),
                    OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli()))))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  private static String historySummaryId(String orderId) {
    return OrderHistorySummary.ID_PREFIX + orderId;
  }

  private static AttributeValue nullableString(String value) {
    if (value == null || value.isBlank()) {
      return AttributeValue.builder().nul(true).build();
    }
    return s(value);
  }

  private static String updateCreateOrderSummary(String statusCountName) {
    return OrderDdbExpressions.UPDATE_SET_PREFIX
        + OrderDdbTokens.NAME_SUB
        + OrderDdbExpressions.CONDITION_UPDATE_CREATE_ORDER_SUMMARY
        + OrderDdbTokens.NAME_SUB
        + ", "
        + OrderDdbTokens.VALUE_SUB
        + "), "
        + OrderDdbTokens.NAME_UPDATED_AT
        + OrderDdbExpressions.OP_EQUALS
        + OrderDdbTokens.VALUE_NOW
        + ", "
        + OrderDdbTokens.NAME_CREATED_AT
        + OrderDdbExpressions.CONDITION_UPDATE_CREATE_ORDER_SUMMARY
        + OrderDdbTokens.NAME_CREATED_AT
        + ", "
        + OrderDdbTokens.VALUE_NOW
        + "), "
        + nameOfOrderSummaryField(OrderDdbSchema.FIELD_TOTAL_COUNT)
        + OrderDdbExpressions.CONDITION_UPDATE_CREATE_ORDER_SUMMARY
        + nameOfOrderSummaryField(OrderDdbSchema.FIELD_TOTAL_COUNT)
        + ", "
        + OrderDdbTokens.VALUE_INITIAL_VER
        + ") + "
        + OrderDdbTokens.VALUE_VER_INCREMENT
        + ", "
        + nameOfOrderSummaryField(statusCountName)
        + OrderDdbExpressions.CONDITION_UPDATE_CREATE_ORDER_SUMMARY
        + nameOfOrderSummaryField(statusCountName)
        + ", "
        + OrderDdbTokens.VALUE_INITIAL_VER
        + ") + "
        + OrderDdbTokens.VALUE_VER_INCREMENT;
  }

  private static Map<String, String> namesForOrderSummaryFields(String statusCountName) {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(OrderDdbTokens.NAME_SUB, OrderDdbSchema.FIELD_USER_SUB);
    names.put(OrderDdbTokens.NAME_CREATED_AT, OrderDdbSchema.FIELD_CREATED_AT);
    names.put(OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT);
    names.put(
        nameOfOrderSummaryField(OrderDdbSchema.FIELD_TOTAL_COUNT),
        OrderDdbSchema.FIELD_TOTAL_COUNT);
    names.put(nameOfOrderSummaryField(statusCountName), statusCountName);
    return names;
  }

  private static String nameOfOrderSummaryField(String field) {
    return OrderDdbTokens.NAME_FIELD_PREFIX + field;
  }

  private static Map<String, String> withVersionName(Map<String, String> names) {
    Map<String, String> copy = new HashMap<>(names);
    copy.put(OrderDdbTokens.NAME_VER, OrderDdbSchema.FIELD_VER);
    return copy;
  }

  private static Map<String, AttributeValue> withVersionValues(Map<String, AttributeValue> values) {
    Map<String, AttributeValue> copy = new HashMap<>(values);
    copy.put(OrderDdbTokens.VALUE_INITIAL_VER, n(0L));
    copy.put(OrderDdbTokens.VALUE_VER_INCREMENT, n(1L));
    return copy;
  }

}

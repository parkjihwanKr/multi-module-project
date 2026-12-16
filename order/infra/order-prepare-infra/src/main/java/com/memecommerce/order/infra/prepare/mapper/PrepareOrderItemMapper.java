package com.memecommerce.order.infra.prepare.mapper;

import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.n;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.s;

import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.port.service.prepare.usecase.command.DraftPrepareCommand;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class PrepareOrderItemMapper {
  public static Map<String, AttributeValue> orderItemForPrepare(
      DraftPrepareCommand command, Instant now) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(OrderDdbSchema.FIELD_ID, s(command.getCurrentOrderId()));
    item.put(OrderDdbSchema.FIELD_ORDER_TYPE, s(command.getOrderType().getCode()));
    item.put(OrderDdbSchema.FIELD_IDEMPOTENCY_KEY, s(command.getIdempotencyKey()));
    item.put(OrderDdbSchema.FIELD_STATUS, s(OrderStatus.PAYMENT_PENDING.getCode()));
    item.put(OrderDdbSchema.FIELD_TARGET_ID, s(command.getTargetId()));
    item.put(OrderDdbSchema.FIELD_ORDERED_SUB, s(command.getOrderedSub()));
    putNullableString(item, OrderDdbSchema.FIELD_ITEM_OWNER_SUB, command.getItemOwnerSub());
    putNullableString(
        item, OrderDdbSchema.FIELD_ITEM_OWNER_NICKNAME, command.getItemOwnerNickname());
    putNullableString(
        item, OrderDdbSchema.FIELD_ITEM_COVER_IMAGE_KEY, command.getItemCoverImageKey());
    putNullableString(item, OrderDdbSchema.FIELD_ITEM_NAME, command.getItemName());
    putNullableString(item, OrderDdbSchema.FIELD_ITEM_DESCRIPTION, command.getItemDescription());
    item.put(OrderDdbSchema.FIELD_QUANTITY, n(command.getQuantity()));
    item.put(OrderDdbSchema.FIELD_PRICE, n(command.getUnitPrice()));
    item.put(OrderDdbSchema.FIELD_TOTAL_PRICE, n(command.getTotalPrice()));
    item.put(OrderDdbSchema.FIELD_RECIPIENT_NAME, s(command.getRecipientName()));
    item.put(OrderDdbSchema.FIELD_RECIPIENT_PHONE_NUMBER, s(command.getRecipientPhoneNumber()));
    item.put(OrderDdbSchema.FIELD_RECIPIENT_ADDRESS, s(command.getRecipientAddress()));
    item.put(
        OrderDdbSchema.FIELD_SHIPPING_MEMO,
        s(command.getShippingMemo() == null ? OrderDdbSchema.EMPTY : command.getShippingMemo()));
    item.put(OrderDdbSchema.FIELD_CREATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbSchema.FIELD_UPDATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbSchema.FIELD_VER, n(1L));
    item.put(OrderDdbSchema.FIELD_IS_DELETED, AttributeValue.builder().bool(false).build());
    return item;
  }

  private static void putNullableString(
      Map<String, AttributeValue> item, String fieldName, String value) {
    if (value == null || value.isBlank()) {
      return;
    }
    item.put(fieldName, s(value));
  }
}

package com.memecommerce.order.infra.mapper;

import static com.memecommerce.order.infra.mapper.OrderDdbAttributeReader.readBigDecimal;
import static com.memecommerce.order.infra.mapper.OrderDdbAttributeReader.readBool;
import static com.memecommerce.order.infra.mapper.OrderDdbAttributeReader.readInstantEpochMillis;
import static com.memecommerce.order.infra.mapper.OrderDdbAttributeReader.readLong;
import static com.memecommerce.order.infra.mapper.OrderDdbAttributeReader.readS;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderTerminationReason;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.constants.OrderDdbSchema;
import com.memecommerce.order.infra.constants.OrderDdbTokens;
import com.memecommerce.order.port.usecase.txn.command.CancelTxnCommand;
import com.memecommerce.order.port.usecase.txn.command.DraftPrepareCommand;
import com.memecommerce.order.port.usecase.txn.command.PatchTxnCommand;
import com.memecommerce.order.port.usecase.txn.command.PrepareOutboxCommand;
import com.memecommerce.order.port.usecase.txn.result.PatchTxnResult;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class OrderTxnItemMapper {
  private OrderTxnItemMapper() {}

  public static Map<String, AttributeValue> orderItemForPrepare(
      DraftPrepareCommand command, Instant now) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(OrderDdbSchema.FIELD_ID, s(command.getCurrentOrderId()));
    item.put(OrderDdbSchema.FIELD_ORDER_TYPE, s(command.getOrderType().getCode()));
    item.put(OrderDdbSchema.FIELD_IDEMPOTENCY_KEY, s(command.getIdempotencyKey()));
    item.put(OrderDdbSchema.FIELD_STATUS, s(OrderStatus.PAYMENT_PENDING.getCode()));
    item.put(OrderDdbSchema.FIELD_TARGET_ID, s(command.getProductId()));
    item.put(OrderDdbSchema.FIELD_ORDERED_SUB, s(command.getOrderedSub()));
    putNullableString(item, OrderDdbSchema.FIELD_ITEM_OWNER_SUB, command.getItemOwnerSub());
    putNullableString(item, OrderDdbSchema.FIELD_ITEM_OWNER_NICKNAME, command.getItemOwnerNickname());
    putNullableString(item, OrderDdbSchema.FIELD_ITEM_COVER_IMAGE_KEY, command.getItemCoverImageKey());
    putNullableString(item, OrderDdbSchema.FIELD_ITEM_NAME, command.getItemName());
    item.put(OrderDdbSchema.FIELD_QUANTITY, n(command.getQuantity()));
    item.put(OrderDdbSchema.FIELD_PRICE, n(command.getAmount()));
    item.put(OrderDdbSchema.FIELD_TOTAL_PRICE, n(command.getAmount()));
    item.put(OrderDdbSchema.FIELD_RECIPIENT_NAME, s(command.getRecipientName()));
    item.put(OrderDdbSchema.FIELD_RECIPIENT_PHONE_NUMBER, s(command.getRecipientPhoneNumber()));
    item.put(OrderDdbSchema.FIELD_RECIPIENT_ADDRESS, s(command.getRecipientAddress()));
    item.put(
        OrderDdbSchema.FIELD_SHIPPING_MEMO,
        s(command.getShippingMemo() == null ? OrderDdbSchema.EMPTY : command.getShippingMemo()));
    item.put(OrderDdbSchema.FIELD_CREATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbSchema.FIELD_UPDATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbSchema.FIELD_VER, n(0L));
    item.put(OrderDdbSchema.FIELD_IS_DELETED, AttributeValue.builder().bool(false).build());
    return item;
  }

  public static Map<String, AttributeValue> outboxItemForCancel(
      CancelTxnCommand command, String outboxId, Instant now) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(OrderDdbSchema.OUTBOX_FIELD_ID, s(outboxId));
    item.put(OrderDdbSchema.OUTBOX_FIELD_ORDER_ID, s(command.getId()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_ORDER_TYPE, s(OrderType.PRODUCT.getCode()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_TARGET_ID, s(command.getProductId()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_QTY, n(command.getQuantity()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_ORDERED_SUB, s(command.getOrderedSub()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_TYPE, s(OrderDdbSchema.OUTBOX_TYPE_INVENTORY_RELEASE));
    item.put(OrderDdbSchema.OUTBOX_FIELD_STATUS, s(OrderDdbSchema.OUTBOX_STATUS_PENDING));
    item.put(OrderDdbSchema.OUTBOX_FIELD_PAYLOAD, s(OrderDdbSchema.EMPTY));
    item.put(OrderDdbSchema.OUTBOX_FIELD_CREATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_UPDATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_LAST_ERROR, s(OrderDdbSchema.EMPTY));
    return item;
  }

  public static Map<String, AttributeValue> prepareOutboxItem(
      PrepareOutboxCommand command, Instant now) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(OrderDdbSchema.OUTBOX_FIELD_ID, s(command.getOutboxId()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_ORDER_ID, s(command.getOrderId()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_TYPE, s(command.getType()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_STATUS, s(OrderDdbSchema.OUTBOX_STATUS_PENDING));
    item.put(OrderDdbSchema.OUTBOX_FIELD_PAYLOAD, s(command.getPayloadJson()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_CREATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_UPDATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_LAST_ERROR, s(OrderDdbSchema.EMPTY));
    return item;
  }

  public static Map<String, AttributeValue> paymentConfirmedOutboxItem(
      PatchTxnCommand command, Instant now) {
    String outboxId = paymentConfirmedOutboxId(command);
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(OrderDdbSchema.OUTBOX_FIELD_ID, s(outboxId));
    item.put(OrderDdbSchema.OUTBOX_FIELD_ORDER_ID, s(command.getOrderId()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_ORDER_TYPE, s(OrderType.PRODUCT.getCode()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_TARGET_ID, s(command.getProductId()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_QTY, n(command.getQuantity()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_ORDERED_SUB, s(command.getOrderedSub()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_IDEMPOTENCY_KEY, s(command.getIdempotencyKey()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_PAYMENT_ID, s(command.getPaymentId()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_PAYMENT_KEY, s(command.getPaymentKey()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_AMOUNT, n(command.getAmount()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_CURRENCY, s(command.getCurrency()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_TYPE, s(OrderDdbSchema.OUTBOX_TYPE_PAYMENT_CONFIRMED));
    item.put(OrderDdbSchema.OUTBOX_FIELD_STATUS, s(OrderDdbSchema.OUTBOX_STATUS_PENDING));
    item.put(OrderDdbSchema.OUTBOX_FIELD_PAYLOAD, s(paymentConfirmedPayload(command, outboxId, now)));
    item.put(OrderDdbSchema.OUTBOX_FIELD_CREATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_UPDATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_LAST_ERROR, s(OrderDdbSchema.EMPTY));
    return item;
  }

  public static PatchTxnResult toPatchTxnResult(Map<String, AttributeValue> attrs) {
    if (attrs == null || attrs.isEmpty()) {
      throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
    }
    return PatchTxnResult.of(
        readS(attrs, OrderDdbSchema.FIELD_ID),
        readS(attrs, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY),
        readS(attrs, OrderDdbSchema.FIELD_TARGET_ID),
        readLong(attrs, OrderDdbSchema.FIELD_QUANTITY),
        readS(attrs, OrderDdbSchema.FIELD_STATUS));
  }

  public static Order toOrder(Map<String, AttributeValue> attrs) {
    if (attrs == null || attrs.isEmpty()) return null;

    String cancelReasonCode = readS(attrs, OrderDdbSchema.FIELD_CANCEL_REASON);
    if (cancelReasonCode == null) {
      cancelReasonCode = readS(attrs, OrderDdbSchema.FIELD_CANCEL_REASON_CODE);
    }

    return Order.Builder.builder()
        .id(readS(attrs, OrderDdbSchema.FIELD_ID))
        .orderType(OrderType.from(readS(attrs, OrderDdbSchema.FIELD_ORDER_TYPE)))
        .productId(readS(attrs, OrderDdbSchema.FIELD_TARGET_ID))
        .quantity(readLong(attrs, OrderDdbSchema.FIELD_QUANTITY))
        .status(OrderStatus.from(readS(attrs, OrderDdbSchema.FIELD_STATUS)))
        .orderedSub(readS(attrs, OrderDdbSchema.FIELD_ORDERED_SUB))
        .idempotencyKey(readS(attrs, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY))
        .recipientName(readS(attrs, OrderDdbSchema.FIELD_RECIPIENT_NAME))
        .recipientPhoneNumber(readS(attrs, OrderDdbSchema.FIELD_RECIPIENT_PHONE_NUMBER))
        .recipientAddress(readS(attrs, OrderDdbSchema.FIELD_RECIPIENT_ADDRESS))
        .shippingMemo(readS(attrs, OrderDdbSchema.FIELD_SHIPPING_MEMO))
        .createdAt(readInstantEpochMillis(attrs, OrderDdbSchema.FIELD_CREATED_AT))
        .updatedAt(readInstantEpochMillis(attrs, OrderDdbSchema.FIELD_UPDATED_AT))
        .cancelledAt(readInstantEpochMillis(attrs, OrderDdbSchema.FIELD_CANCELLED_AT))
        .cancelReason(OrderTerminationReason.fromCode(cancelReasonCode))
        .isDeleted(readBool(attrs, OrderDdbSchema.FIELD_IS_DELETED))
        .price(readBigDecimal(attrs, OrderDdbSchema.FIELD_PRICE))
        .totalPrice(readBigDecimal(attrs, OrderDdbSchema.FIELD_TOTAL_PRICE))
        .paidAt(readInstantEpochMillis(attrs, OrderDdbSchema.FIELD_PAID_AT))
        .ver(readLong(attrs, OrderDdbSchema.FIELD_VER))
        .itemOwnerSub(readS(attrs, OrderDdbSchema.FIELD_ITEM_OWNER_SUB))
        .itemOwnerNickname(readS(attrs, OrderDdbSchema.FIELD_ITEM_OWNER_NICKNAME))
        .itemCoverImageKey(readS(attrs, OrderDdbSchema.FIELD_ITEM_COVER_IMAGE_KEY))
        .itemName(readS(attrs, OrderDdbSchema.FIELD_ITEM_NAME))
        .itemDescription(readS(attrs, OrderDdbSchema.FIELD_ITEM_DESCRIPTION))
        .paymentKey(readS(attrs, OrderDdbSchema.FIELD_PAYMENT_KEY))
        .paymentProvider(readS(attrs, OrderDdbSchema.FIELD_PAYMENT_PROVIDER))
        .paymentMethod(readS(attrs, OrderDdbSchema.FIELD_PAYMENT_METHOD))
        .build();
  }

  private static String paymentConfirmedOutboxId(PatchTxnCommand command) {
    return OrderDdbSchema.OUTBOX_TYPE_PAYMENT_CONFIRMED
        + OrderDdbSchema.OUTBOX_ID_DELIMITER
        + command.getOrderId()
        + OrderDdbSchema.OUTBOX_ID_DELIMITER
        + command.getPaymentId();
  }

  private static String paymentConfirmedPayload(
      PatchTxnCommand command, String outboxId, Instant now) {
    return "{"
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_ID, outboxId) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_TYPE, OrderDdbSchema.OUTBOX_TYPE_PAYMENT_CONFIRMED) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_STATUS, OrderDdbSchema.OUTBOX_STATUS_PENDING) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_ORDER_ID, command.getOrderId()) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_ORDER_TYPE, OrderType.PRODUCT.getCode()) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_IDEMPOTENCY_KEY, command.getIdempotencyKey()) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_TARGET_ID, command.getProductId()) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_ORDERED_SUB, command.getOrderedSub()) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_PAYMENT_ID, command.getPaymentId()) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_PAYMENT_KEY, command.getPaymentKey()) + ","
        + jsonNumberField(OrderDdbSchema.OUTBOX_FIELD_QTY, command.getQuantity()) + ","
        + jsonNumberField(OrderDdbSchema.OUTBOX_FIELD_AMOUNT, command.getAmount()) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_CURRENCY, command.getCurrency()) + ","
        + jsonNumberField(OrderDdbSchema.OUTBOX_FIELD_CREATED_AT, now.toEpochMilli())
        + "}";
  }

  private static AttributeValue s(String value) {
    return AttributeValue.builder().s(value).build();
  }

  private static void putNullableString(
      Map<String, AttributeValue> item, String fieldName, String value) {
    if (value == null || value.isBlank()) {
      return;
    }
    item.put(fieldName, s(value));
  }

  private static AttributeValue n(long value) {
    return AttributeValue.builder().n(Long.toString(value)).build();
  }

  private static String jsonField(String name, String value) {
    return "\"" + jsonEscape(name) + "\":\"" + jsonEscape(value) + "\"";
  }

  private static String jsonNumberField(String name, long value) {
    return "\"" + jsonEscape(name) + "\":" + value;
  }

  private static String jsonEscape(String value) {
    if (value == null) return OrderDdbSchema.EMPTY;
    return value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
        .replace("\r", "\\r")
        .replace("\t", "\\t");
  }
}

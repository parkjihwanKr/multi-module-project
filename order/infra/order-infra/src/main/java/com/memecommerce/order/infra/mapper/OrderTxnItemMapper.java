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
import com.memecommerce.order.infra.constants.OrderDdbConstants;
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
    item.put(OrderDdbConstants.FIELD_ID, s(command.getCurrentOrderId()));
    item.put(OrderDdbConstants.FIELD_ORDER_TYPE, s(command.getOrderType().getCode()));
    item.put(OrderDdbConstants.FIELD_IDEMPOTENCY_KEY, s(command.getIdempotencyKey()));
    item.put(OrderDdbConstants.FIELD_STATUS, s(OrderStatus.PAYMENT_PENDING.getCode()));
    item.put(OrderDdbConstants.FIELD_PRODUCT_ID, s(command.getProductId()));
    item.put(OrderDdbConstants.FIELD_ORDERED_SUB, s(command.getOrderedSub()));
    item.put(OrderDdbConstants.FIELD_QUANTITY, n(command.getQuantity()));
    item.put(OrderDdbConstants.FIELD_PRICE, n(command.getAmount()));
    item.put(OrderDdbConstants.FIELD_TOTAL_PRICE, n(command.getAmount()));
    item.put(OrderDdbConstants.FIELD_RECIPIENT_NAME, s(command.getRecipientName()));
    item.put(OrderDdbConstants.FIELD_RECIPIENT_PHONE_NUMBER, s(command.getRecipientPhoneNumber()));
    item.put(OrderDdbConstants.FIELD_RECIPIENT_ADDRESS, s(command.getRecipientAddress()));
    item.put(
        OrderDdbConstants.FIELD_SHIPPING_MEMO,
        s(command.getShippingMemo() == null ? OrderDdbConstants.EMPTY : command.getShippingMemo()));
    item.put(OrderDdbConstants.FIELD_CREATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbConstants.FIELD_UPDATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbConstants.FIELD_VER, n(0L));
    item.put(OrderDdbConstants.FIELD_IS_DELETED, AttributeValue.builder().bool(false).build());
    return item;
  }

  public static Map<String, AttributeValue> outboxItemForCancel(
      CancelTxnCommand command, String outboxId, Instant now) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(OrderDdbConstants.OUTBOX_FIELD_ID, s(outboxId));
    item.put(OrderDdbConstants.OUTBOX_FIELD_ORDER_ID, s(command.getId()));
    item.put(OrderDdbConstants.OUTBOX_FIELD_ORDER_TYPE, s(OrderType.PRODUCT.getCode()));
    item.put(OrderDdbConstants.OUTBOX_FIELD_PRODUCT_ID, s(command.getProductId()));
    item.put(OrderDdbConstants.OUTBOX_FIELD_QTY, n(command.getQuantity()));
    item.put(OrderDdbConstants.OUTBOX_FIELD_ORDERED_SUB, s(command.getOrderedSub()));
    item.put(OrderDdbConstants.OUTBOX_FIELD_TYPE, s(OrderDdbConstants.OUTBOX_TYPE_INVENTORY_RELEASE));
    item.put(OrderDdbConstants.OUTBOX_FIELD_STATUS, s(OrderDdbConstants.OUTBOX_STATUS_PENDING));
    item.put(OrderDdbConstants.OUTBOX_FIELD_PAYLOAD, s(OrderDdbConstants.EMPTY));
    item.put(OrderDdbConstants.OUTBOX_FIELD_CREATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbConstants.OUTBOX_FIELD_UPDATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbConstants.OUTBOX_FIELD_LAST_ERROR, s(OrderDdbConstants.EMPTY));
    return item;
  }

  public static Map<String, AttributeValue> prepareOutboxItem(
      PrepareOutboxCommand command, Instant now) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(OrderDdbConstants.OUTBOX_FIELD_ID, s(command.getOutboxId()));
    item.put(OrderDdbConstants.OUTBOX_FIELD_ORDER_ID, s(command.getOrderId()));
    item.put(OrderDdbConstants.OUTBOX_FIELD_TYPE, s(command.getType()));
    item.put(OrderDdbConstants.OUTBOX_FIELD_STATUS, s(OrderDdbConstants.OUTBOX_STATUS_PENDING));
    item.put(OrderDdbConstants.OUTBOX_FIELD_PAYLOAD, s(command.getPayloadJson()));
    item.put(OrderDdbConstants.OUTBOX_FIELD_CREATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbConstants.OUTBOX_FIELD_UPDATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbConstants.OUTBOX_FIELD_LAST_ERROR, s(OrderDdbConstants.EMPTY));
    return item;
  }

  public static Map<String, AttributeValue> paymentConfirmedOutboxItem(
      PatchTxnCommand command, Instant now) {
    String outboxId = paymentConfirmedOutboxId(command);
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(OrderDdbConstants.OUTBOX_FIELD_ID, s(outboxId));
    item.put(OrderDdbConstants.OUTBOX_FIELD_ORDER_ID, s(command.getOrderId()));
    item.put(OrderDdbConstants.OUTBOX_FIELD_ORDER_TYPE, s(OrderType.PRODUCT.getCode()));
    item.put(OrderDdbConstants.OUTBOX_FIELD_PRODUCT_ID, s(command.getProductId()));
    item.put(OrderDdbConstants.OUTBOX_FIELD_QTY, n(command.getQuantity()));
    item.put(OrderDdbConstants.OUTBOX_FIELD_ORDERED_SUB, s(command.getOrderedSub()));
    item.put(OrderDdbConstants.OUTBOX_FIELD_IDEMPOTENCY_KEY, s(command.getIdempotencyKey()));
    item.put(OrderDdbConstants.OUTBOX_FIELD_PAYMENT_ID, s(command.getPaymentId()));
    item.put(OrderDdbConstants.OUTBOX_FIELD_PAYMENT_KEY, s(command.getPaymentKey()));
    item.put(OrderDdbConstants.OUTBOX_FIELD_AMOUNT, n(command.getAmount()));
    item.put(OrderDdbConstants.OUTBOX_FIELD_CURRENCY, s(command.getCurrency()));
    item.put(OrderDdbConstants.OUTBOX_FIELD_TYPE, s(OrderDdbConstants.OUTBOX_TYPE_PAYMENT_CONFIRMED));
    item.put(OrderDdbConstants.OUTBOX_FIELD_STATUS, s(OrderDdbConstants.OUTBOX_STATUS_PENDING));
    item.put(OrderDdbConstants.OUTBOX_FIELD_PAYLOAD, s(paymentConfirmedPayload(command, outboxId, now)));
    item.put(OrderDdbConstants.OUTBOX_FIELD_CREATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbConstants.OUTBOX_FIELD_UPDATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbConstants.OUTBOX_FIELD_LAST_ERROR, s(OrderDdbConstants.EMPTY));
    return item;
  }

  public static PatchTxnResult toPatchTxnResult(Map<String, AttributeValue> attrs) {
    if (attrs == null || attrs.isEmpty()) {
      throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
    }
    return PatchTxnResult.of(
        readS(attrs, OrderDdbConstants.FIELD_ID),
        readS(attrs, OrderDdbConstants.FIELD_IDEMPOTENCY_KEY),
        readS(attrs, OrderDdbConstants.FIELD_PRODUCT_ID),
        readLong(attrs, OrderDdbConstants.FIELD_QUANTITY),
        readS(attrs, OrderDdbConstants.FIELD_STATUS));
  }

  public static Order toOrder(Map<String, AttributeValue> attrs) {
    if (attrs == null || attrs.isEmpty()) return null;

    String cancelReasonCode = readS(attrs, OrderDdbConstants.FIELD_CANCEL_REASON);
    if (cancelReasonCode == null) {
      cancelReasonCode = readS(attrs, OrderDdbConstants.FIELD_CANCEL_REASON_CODE);
    }

    return Order.Builder.builder()
        .id(readS(attrs, OrderDdbConstants.FIELD_ID))
        .orderType(OrderType.from(readS(attrs, OrderDdbConstants.FIELD_ORDER_TYPE)))
        .productId(readS(attrs, OrderDdbConstants.FIELD_PRODUCT_ID))
        .quantity(readLong(attrs, OrderDdbConstants.FIELD_QUANTITY))
        .status(OrderStatus.from(readS(attrs, OrderDdbConstants.FIELD_STATUS)))
        .orderedSub(readS(attrs, OrderDdbConstants.FIELD_ORDERED_SUB))
        .idempotencyKey(readS(attrs, OrderDdbConstants.FIELD_IDEMPOTENCY_KEY))
        .recipientName(readS(attrs, OrderDdbConstants.FIELD_RECIPIENT_NAME))
        .recipientPhoneNumber(readS(attrs, OrderDdbConstants.FIELD_RECIPIENT_PHONE_NUMBER))
        .recipientAddress(readS(attrs, OrderDdbConstants.FIELD_RECIPIENT_ADDRESS))
        .shippingMemo(readS(attrs, OrderDdbConstants.FIELD_SHIPPING_MEMO))
        .createdAt(readInstantEpochMillis(attrs, OrderDdbConstants.FIELD_CREATED_AT))
        .updatedAt(readInstantEpochMillis(attrs, OrderDdbConstants.FIELD_UPDATED_AT))
        .cancelledAt(readInstantEpochMillis(attrs, OrderDdbConstants.FIELD_CANCELLED_AT))
        .cancelReason(OrderTerminationReason.fromCode(cancelReasonCode))
        .isDeleted(readBool(attrs, OrderDdbConstants.FIELD_IS_DELETED))
        .price(readBigDecimal(attrs, OrderDdbConstants.FIELD_PRICE))
        .totalPrice(readBigDecimal(attrs, OrderDdbConstants.FIELD_TOTAL_PRICE))
        .paidAt(readInstantEpochMillis(attrs, OrderDdbConstants.FIELD_PAID_AT))
        .ver(readLong(attrs, OrderDdbConstants.FIELD_VER))
        .productOwnerSub(readS(attrs, OrderDdbConstants.FIELD_PRODUCT_OWNER_SUB))
        .productOwnerNickname(readS(attrs, OrderDdbConstants.FIELD_PRODUCT_OWNER_NICKNAME))
        .productCoverImageKey(readS(attrs, OrderDdbConstants.FIELD_PRODUCT_COVER_IMAGE_KEY))
        .productName(readS(attrs, OrderDdbConstants.FIELD_PRODUCT_NAME))
        .productDescription(readS(attrs, OrderDdbConstants.FIELD_PRODUCT_DESCRIPTION))
        .paymentKey(readS(attrs, OrderDdbConstants.FIELD_PAYMENT_KEY))
        .paymentProvider(readS(attrs, OrderDdbConstants.FIELD_PAYMENT_PROVIDER))
        .paymentMethod(readS(attrs, OrderDdbConstants.FIELD_PAYMENT_METHOD))
        .build();
  }

  private static String paymentConfirmedOutboxId(PatchTxnCommand command) {
    return OrderDdbConstants.OUTBOX_TYPE_PAYMENT_CONFIRMED
        + OrderDdbConstants.OUTBOX_ID_DELIMITER
        + command.getOrderId()
        + OrderDdbConstants.OUTBOX_ID_DELIMITER
        + command.getPaymentId();
  }

  private static String paymentConfirmedPayload(
      PatchTxnCommand command, String outboxId, Instant now) {
    return "{"
        + jsonField(OrderDdbConstants.OUTBOX_FIELD_ID, outboxId) + ","
        + jsonField(OrderDdbConstants.OUTBOX_FIELD_TYPE, OrderDdbConstants.OUTBOX_TYPE_PAYMENT_CONFIRMED) + ","
        + jsonField(OrderDdbConstants.OUTBOX_FIELD_STATUS, OrderDdbConstants.OUTBOX_STATUS_PENDING) + ","
        + jsonField(OrderDdbConstants.OUTBOX_FIELD_ORDER_ID, command.getOrderId()) + ","
        + jsonField(OrderDdbConstants.OUTBOX_FIELD_ORDER_TYPE, OrderType.PRODUCT.getCode()) + ","
        + jsonField(OrderDdbConstants.OUTBOX_FIELD_IDEMPOTENCY_KEY, command.getIdempotencyKey()) + ","
        + jsonField(OrderDdbConstants.OUTBOX_FIELD_PRODUCT_ID, command.getProductId()) + ","
        + jsonField(OrderDdbConstants.OUTBOX_FIELD_ORDERED_SUB, command.getOrderedSub()) + ","
        + jsonField(OrderDdbConstants.OUTBOX_FIELD_PAYMENT_ID, command.getPaymentId()) + ","
        + jsonField(OrderDdbConstants.OUTBOX_FIELD_PAYMENT_KEY, command.getPaymentKey()) + ","
        + jsonNumberField(OrderDdbConstants.OUTBOX_FIELD_QTY, command.getQuantity()) + ","
        + jsonNumberField(OrderDdbConstants.OUTBOX_FIELD_AMOUNT, command.getAmount()) + ","
        + jsonField(OrderDdbConstants.OUTBOX_FIELD_CURRENCY, command.getCurrency()) + ","
        + jsonNumberField(OrderDdbConstants.OUTBOX_FIELD_CREATED_AT, now.toEpochMilli())
        + "}";
  }

  private static AttributeValue s(String value) {
    return AttributeValue.builder().s(value).build();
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
    if (value == null) return OrderDdbConstants.EMPTY;
    return value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
        .replace("\r", "\\r")
        .replace("\t", "\\t");
  }
}

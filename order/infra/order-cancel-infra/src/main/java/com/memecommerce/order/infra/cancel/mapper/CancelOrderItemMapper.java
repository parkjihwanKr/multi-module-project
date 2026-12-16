package com.memecommerce.order.infra.cancel.mapper;

import static com.memecommerce.order.infra.ddb.mapper.OrderDdbAttributeReader.readBigDecimal;
import static com.memecommerce.order.infra.ddb.mapper.OrderDdbAttributeReader.readBool;
import static com.memecommerce.order.infra.ddb.mapper.OrderDdbAttributeReader.readInstantEpochMillis;
import static com.memecommerce.order.infra.ddb.mapper.OrderDdbAttributeReader.readLong;
import static com.memecommerce.order.infra.ddb.mapper.OrderDdbAttributeReader.readS;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.n;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.s;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderTerminationReason;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.port.cancel.usecase.command.CancelTxnCommand;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class CancelOrderItemMapper {
  public static Map<String, AttributeValue> outboxItemForCancel(
      CancelTxnCommand command, String outboxId, Instant now) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(OrderDdbSchema.OUTBOX_FIELD_ID, s(outboxId));
    item.put(OrderDdbSchema.OUTBOX_FIELD_ORDER_ID, s(command.getId()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_ORDER_TYPE, s(OrderType.PRODUCT.getCode()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_TARGET_ID, s(command.getTargetId()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_QTY, n(command.getQuantity()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_ORDERED_SUB, s(command.getOrderedSub()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_IDEMPOTENCY_KEY, s(command.getIdempotencyKey()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_TYPE, s(OrderDdbSchema.OUTBOX_TYPE_INVENTORY_RELEASE));
    item.put(OrderDdbSchema.OUTBOX_FIELD_STATUS, s(OrderDdbSchema.OUTBOX_STATUS_PENDING));
    item.put(OrderDdbSchema.OUTBOX_FIELD_PAYLOAD, s(OrderDdbSchema.EMPTY));
    item.put(OrderDdbSchema.OUTBOX_FIELD_CREATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_UPDATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_LAST_ERROR, s(OrderDdbSchema.EMPTY));
    return item;
  }

  public static Order toOrder(Map<String, AttributeValue> attrs) {
    if (attrs == null || attrs.isEmpty()) return null;

    String cancelReasonCode = readS(attrs, OrderDdbSchema.FIELD_CANCEL_REASON);
    if (cancelReasonCode == null) {
      cancelReasonCode = readS(attrs, OrderDdbSchema.FIELD_CANCEL_REASON_CODE);
    }

    return Order.builder()
        .id(readS(attrs, OrderDdbSchema.FIELD_ID))
        .orderType(OrderType.from(readS(attrs, OrderDdbSchema.FIELD_ORDER_TYPE)))
        .targetId(readS(attrs, OrderDdbSchema.FIELD_TARGET_ID))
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
        .completedAt(readInstantEpochMillis(attrs, OrderDdbSchema.FIELD_COMPLETED_AT))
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
}

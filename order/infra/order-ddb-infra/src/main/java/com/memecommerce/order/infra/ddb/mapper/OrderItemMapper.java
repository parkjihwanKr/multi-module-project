package com.memecommerce.order.infra.ddb.mapper;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderLine;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderTerminationReason;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public abstract class OrderItemMapper {
  protected OrderItemMapper() {}

  public static Map<String, AttributeValue> toItem(Order order) {
    Map<String, AttributeValue> item = new HashMap<>();
    putString(item, "storageScope", order.getStorageScope());
    putString(item, "campaignId", order.getCampaignId());
    putString(item, OrderDdbSchema.FIELD_ID, order.getId());
    putString(item, OrderDdbSchema.FIELD_ORDER_TYPE, order.getOrderType().getCode());
    if (order.getLines().isEmpty()) {
      putString(item, OrderDdbSchema.FIELD_TARGET_ID, order.getTargetId());
      putDecimal(item, OrderDdbSchema.FIELD_PRICE, order.getPrice());
    }
    putDecimal(item, OrderDdbSchema.FIELD_TOTAL_PRICE, order.getTotalPrice());
    if (!order.getLines().isEmpty())
      putInstant(item, OrderDdbSchema.FIELD_EXPIRES_AT, order.getExpiresAt());
    putLong(item, OrderDdbSchema.FIELD_QUANTITY, order.getQuantity());
    putString(
        item,
        OrderDdbSchema.FIELD_STATUS,
        order.getStatus() == null ? null : order.getStatus().getCode());
    putInstant(item, OrderDdbSchema.FIELD_CREATED_AT, order.getCreatedAt());
    putInstant(item, OrderDdbSchema.FIELD_UPDATED_AT, order.getUpdatedAt());
    putInstant(item, OrderDdbSchema.FIELD_PAID_AT, order.getPaidAt());
    putInstant(item, OrderDdbSchema.FIELD_COMPLETED_AT, order.getCompletedAt());
    putLong(item, OrderDdbSchema.FIELD_VER, order.getVer());
    putString(item, OrderDdbSchema.FIELD_ORDERED_SUB, order.getOrderedSub());
    putString(item, OrderDdbSchema.FIELD_ITEM_OWNER_SUB, order.getItemOwnerSub());
    putString(item, OrderDdbSchema.FIELD_ITEM_OWNER_NICKNAME, order.getItemOwnerNickname());
    putString(item, OrderDdbSchema.FIELD_ITEM_COVER_IMAGE_KEY, order.getItemCoverImageKey());
    putString(item, OrderDdbSchema.FIELD_ITEM_NAME, order.getItemName());
    putString(item, OrderDdbSchema.FIELD_ITEM_DESCRIPTION, order.getItemDescription());
    putString(item, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY, order.getIdempotencyKey());
    putString(item, OrderDdbSchema.FIELD_PAYMENT_PROVIDER, order.getPaymentProvider());
    putString(item, OrderDdbSchema.FIELD_PAYMENT_METHOD, order.getPaymentMethod());
    putInstant(item, OrderDdbSchema.FIELD_CANCELLED_AT, order.getCancelledAt());
    putString(
        item,
        OrderDdbSchema.FIELD_CANCEL_REASON,
        order.getCancelReason() == null ? null : order.getCancelReason().getCode());
    putBoolean(item, OrderDdbSchema.FIELD_IS_DELETED, order.getIsDeleted());
    putBoolean(item, "physicalOrder", order.isPhysicalProductOrder());
    putString(item, "refundReviewKey", order.getRefundReviewKey());
    putLong(item, "returnShippingCost", order.getReturnShippingCost());
    putLong(item, "approvedRefundAmount", order.getApprovedRefundAmount());
    putString(item, OrderDdbSchema.FIELD_RECIPIENT_NAME, order.getRecipientName());
    putString(item, OrderDdbSchema.FIELD_RECIPIENT_PHONE_NUMBER, order.getRecipientPhoneNumber());
    putString(item, OrderDdbSchema.FIELD_RECIPIENT_ADDRESS, order.getRecipientAddress());
    putString(item, OrderDdbSchema.FIELD_SHIPPING_MEMO, order.getShippingMemo());
    putString(item, OrderDdbSchema.FIELD_CONFIRM_KEY, order.getConfirmKey());
    putString(item, OrderDdbSchema.FIELD_CONFIRM_PAYMENT_KEY, order.getConfirmPaymentKey());
    putString(item, OrderDdbSchema.FIELD_CONFIRM_PROVIDER, order.getConfirmProvider());
    putString(item, OrderDdbSchema.FIELD_CONFIRM_CURRENCY, order.getConfirmCurrency());
    putLines(item, order.getLines());
    return item;
  }

  public static AttributeValue stringAttr(String value) {
    return value == null ? null : AttributeValue.fromS(value);
  }

  public static AttributeValue longAttr(Long value) {
    return value == null ? null : AttributeValue.fromN(Long.toString(value));
  }

  public static AttributeValue decimalAttr(BigDecimal value) {
    return value == null ? null : AttributeValue.fromN(value.toPlainString());
  }

  public static AttributeValue instantEpochMillisAttr(Instant value) {
    return value == null ? null : AttributeValue.fromN(Long.toString(value.toEpochMilli()));
  }

  public static AttributeValue boolAttr(Boolean value) {
    return value == null ? null : AttributeValue.fromBool(value);
  }

  public static Order toDomain(Map<String, AttributeValue> attrs) {
    if (attrs == null || attrs.isEmpty()) {
      throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
    }

    String id = stringValue(attrs, OrderDdbSchema.FIELD_ID);
    if (id == null || id.isBlank()) {
      throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
    }

    return Order.builder().storageScope(stringValue(attrs, "storageScope")).campaignId(stringValue(attrs, "campaignId"))
        .id(id)
        .orderType(orderTypeValue(attrs, OrderDdbSchema.FIELD_ORDER_TYPE))
        .targetId(stringValue(attrs, OrderDdbSchema.FIELD_TARGET_ID))
        .price(decimalValue(attrs, OrderDdbSchema.FIELD_PRICE))
        .totalPrice(decimalValue(attrs, OrderDdbSchema.FIELD_TOTAL_PRICE))
        .quantity(longValue(attrs, OrderDdbSchema.FIELD_QUANTITY))
        .status(statusValue(attrs, OrderDdbSchema.FIELD_STATUS))
        .createdAt(instantEpochMillisValue(attrs, OrderDdbSchema.FIELD_CREATED_AT))
        .updatedAt(instantEpochMillisValue(attrs, OrderDdbSchema.FIELD_UPDATED_AT))
        .paidAt(instantEpochMillisValue(attrs, OrderDdbSchema.FIELD_PAID_AT))
        .completedAt(instantEpochMillisValue(attrs, OrderDdbSchema.FIELD_COMPLETED_AT))
        .ver(longValue(attrs, OrderDdbSchema.FIELD_VER))
        .orderedSub(stringValue(attrs, OrderDdbSchema.FIELD_ORDERED_SUB))
        .itemOwnerSub(stringValue(attrs, OrderDdbSchema.FIELD_ITEM_OWNER_SUB))
        .refundReviewKey(stringValue(attrs, "refundReviewKey"))
        .returnShippingCost(longValue(attrs, "returnShippingCost"))
        .approvedRefundAmount(longValue(attrs, "approvedRefundAmount"))
        .itemOwnerNickname(stringValue(attrs, OrderDdbSchema.FIELD_ITEM_OWNER_NICKNAME))
        .itemCoverImageKey(stringValue(attrs, OrderDdbSchema.FIELD_ITEM_COVER_IMAGE_KEY))
        .itemName(stringValue(attrs, OrderDdbSchema.FIELD_ITEM_NAME))
        .itemDescription(stringValue(attrs, OrderDdbSchema.FIELD_ITEM_DESCRIPTION))
        .idempotencyKey(stringValue(attrs, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY))
        .paymentProvider(stringValue(attrs, OrderDdbSchema.FIELD_PAYMENT_PROVIDER))
        .paymentMethod(stringValue(attrs, OrderDdbSchema.FIELD_PAYMENT_METHOD))
        .cancelledAt(instantEpochMillisValue(attrs, OrderDdbSchema.FIELD_CANCELLED_AT))
        .cancelReason(cancelReasonValue(attrs, OrderDdbSchema.FIELD_CANCEL_REASON))
        .isDeleted(boolValue(attrs, OrderDdbSchema.FIELD_IS_DELETED, false))
        .recipientName(stringValue(attrs, OrderDdbSchema.FIELD_RECIPIENT_NAME))
        .recipientPhoneNumber(stringValue(attrs, OrderDdbSchema.FIELD_RECIPIENT_PHONE_NUMBER))
        .recipientAddress(stringValue(attrs, OrderDdbSchema.FIELD_RECIPIENT_ADDRESS))
        .shippingMemo(stringValue(attrs, OrderDdbSchema.FIELD_SHIPPING_MEMO))
        .confirmKey(stringValue(attrs, OrderDdbSchema.FIELD_CONFIRM_KEY))
        .confirmPaymentKey(stringValue(attrs, OrderDdbSchema.FIELD_CONFIRM_PAYMENT_KEY))
        .confirmProvider(stringValue(attrs, OrderDdbSchema.FIELD_CONFIRM_PROVIDER))
        .confirmCurrency(stringValue(attrs, OrderDdbSchema.FIELD_CONFIRM_CURRENCY))
        .lines(linesValue(attrs, OrderDdbSchema.FIELD_LINES))
        .build();
  }

  protected static String stringValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || Boolean.TRUE.equals(attributeValue.nul())) {
      return null;
    }
    String value = attributeValue.s();
    return (value == null || value.isBlank()) ? null : value;
  }

  protected static Long longValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.n() == null || attributeValue.n().isBlank()) {
      return null;
    }
    return Long.parseLong(attributeValue.n());
  }

  protected static BigDecimal decimalValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.n() == null || attributeValue.n().isBlank()) {
      return null;
    }
    return new BigDecimal(attributeValue.n());
  }

  protected static boolean boolValue(
      Map<String, AttributeValue> item, String fieldName, boolean defaultValue) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.bool() == null) {
      return defaultValue;
    }
    return attributeValue.bool();
  }

  protected static Instant instantEpochMillisValue(
      Map<String, AttributeValue> item, String fieldName) {
    Long epochMillis = longValue(item, fieldName);
    return epochMillis == null ? null : Instant.ofEpochMilli(epochMillis);
  }

  protected static OrderStatus statusValue(Map<String, AttributeValue> item, String fieldName) {
    String statusCode = stringValue(item, fieldName);
    return statusCode == null ? null : OrderStatus.from(statusCode);
  }

  protected static OrderType orderTypeValue(Map<String, AttributeValue> item, String fieldName) {
    String orderTypeCode = stringValue(item, fieldName);
    return OrderType.from(orderTypeCode);
  }

  protected static OrderTerminationReason cancelReasonValue(
      Map<String, AttributeValue> item, String fieldName) {
    String cancelReasonCode = stringValue(item, fieldName);
    return cancelReasonCode == null ? null : OrderTerminationReason.fromCode(cancelReasonCode);
  }

  private static void putString(Map<String, AttributeValue> item, String fieldName, String value) {
    AttributeValue attr = stringAttr(value);
    if (attr != null) item.put(fieldName, attr);
  }

  private static void putLong(Map<String, AttributeValue> item, String fieldName, Long value) {
    AttributeValue attr = longAttr(value);
    if (attr != null) item.put(fieldName, attr);
  }

  private static void putDecimal(
      Map<String, AttributeValue> item, String fieldName, BigDecimal value) {
    AttributeValue attr = decimalAttr(value);
    if (attr != null) item.put(fieldName, attr);
  }

  private static void putInstant(
      Map<String, AttributeValue> item, String fieldName, Instant value) {
    AttributeValue attr = instantEpochMillisAttr(value);
    if (attr != null) item.put(fieldName, attr);
  }

  private static void putBoolean(
      Map<String, AttributeValue> item, String fieldName, Boolean value) {
    AttributeValue attr = boolAttr(value);
    if (attr != null) item.put(fieldName, attr);
  }

  private static void putLines(Map<String, AttributeValue> item, List<OrderLine> lines) {
    if (lines == null || lines.isEmpty()) return;
    List<AttributeValue> values = new ArrayList<>();
    for (OrderLine line : lines) {
      Map<String, AttributeValue> value = new HashMap<>();
      putString(value, OrderDdbSchema.FIELD_LINE_TARGET_TYPE, line.getTargetType().getCode());
      putString(value, OrderDdbSchema.FIELD_TARGET_ID, line.getTargetId());
      putString(value, OrderDdbSchema.FIELD_ITEM_OWNER_SUB, line.getSellerId());
      putString(value, OrderDdbSchema.FIELD_TARGET_ITEM_COLOR, line.getTargetItemColor());
      putString(value, OrderDdbSchema.FIELD_TARGET_ITEM_SIZE, line.getTargetItemSize());
      putLong(value, OrderDdbSchema.FIELD_QUANTITY, line.getQuantity());
      putDecimal(value, OrderDdbSchema.FIELD_LINE_UNIT_PRICE, line.getUnitPrice());
      putDecimal(value, OrderDdbSchema.FIELD_TOTAL_PRICE, line.getTotalPrice());
      putString(value, OrderDdbSchema.FIELD_CART_ITEM_ID, line.getCartItemId());
      putString(value, OrderDdbSchema.FIELD_RESERVATION_ID, line.getReservationId());
      values.add(AttributeValue.fromM(value));
    }
    item.put(OrderDdbSchema.FIELD_LINES, AttributeValue.fromL(values));
  }

  private static List<OrderLine> linesValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue value = item.get(fieldName);
    if (value == null || value.l() == null || value.l().isEmpty()) return List.of();
    List<OrderLine> lines = new ArrayList<>();
    for (AttributeValue attribute : value.l()) {
      Map<String, AttributeValue> line = attribute.m();
      if (line == null) throw OrderCustomException.operationFailed("주문 항목이 손상되었습니다.");
      String targetId = stringValue(line, OrderDdbSchema.FIELD_TARGET_ID);
      String targetType = stringValue(line, OrderDdbSchema.FIELD_LINE_TARGET_TYPE);
      Long quantity = longValue(line, OrderDdbSchema.FIELD_QUANTITY);
      BigDecimal unitPrice = decimalValue(line, OrderDdbSchema.FIELD_LINE_UNIT_PRICE);
      BigDecimal totalPrice = decimalValue(line, OrderDdbSchema.FIELD_TOTAL_PRICE);
      if (targetId == null
          || targetType == null
          || quantity == null
          || unitPrice == null
          || totalPrice == null) throw OrderCustomException.operationFailed("주문 항목이 손상되었습니다.");
      lines.add(
          OrderLine.builder()
              .targetType(
                  OrderType.findByCodeOrName(targetType)
                      .orElseThrow(
                          () -> OrderCustomException.operationFailed("주문 대상 유형이 손상되었습니다.")))
              .targetId(targetId)
              .sellerId(stringValue(line, OrderDdbSchema.FIELD_ITEM_OWNER_SUB))
              .targetItemColor(stringValue(line, OrderDdbSchema.FIELD_TARGET_ITEM_COLOR))
              .targetItemSize(stringValue(line, OrderDdbSchema.FIELD_TARGET_ITEM_SIZE))
              .quantity(quantity)
              .unitPrice(unitPrice)
              .totalPrice(totalPrice)
              .cartItemId(stringValue(line, OrderDdbSchema.FIELD_CART_ITEM_ID))
              .reservationId(stringValue(line, OrderDdbSchema.FIELD_RESERVATION_ID))
              .build());
    }
    return List.copyOf(lines);
  }
}

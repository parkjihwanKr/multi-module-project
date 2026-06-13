package com.memecommerce.order.infra.mapper;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderTerminationReason;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.constants.OrderDdbConstants;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public abstract class OrderItemMapper {
  protected OrderItemMapper() {}

  public static Map<String, AttributeValue> toItem(Order order) {
    Map<String, AttributeValue> item = new HashMap<>();
    putString(item, OrderDdbConstants.FIELD_ID, order.getId());
    putString(item, OrderDdbConstants.FIELD_ORDER_TYPE, order.getOrderType().getCode());
    putString(item, OrderDdbConstants.FIELD_PRODUCT_ID, order.getProductId());
    putDecimal(item, OrderDdbConstants.FIELD_PRICE, order.getPrice());
    putDecimal(item, OrderDdbConstants.FIELD_TOTAL_PRICE, order.getTotalPrice());
    putLong(item, OrderDdbConstants.FIELD_QUANTITY, order.getQuantity());
    putString(
        item,
        OrderDdbConstants.FIELD_STATUS,
        order.getStatus() == null ? null : order.getStatus().getCode());
    putInstant(item, OrderDdbConstants.FIELD_CREATED_AT, order.getCreatedAt());
    putInstant(item, OrderDdbConstants.FIELD_UPDATED_AT, order.getUpdatedAt());
    putInstant(item, OrderDdbConstants.FIELD_PAID_AT, order.getPaidAt());
    putLong(item, OrderDdbConstants.FIELD_VER, order.getVer());
    putString(item, OrderDdbConstants.FIELD_ORDERED_SUB, order.getOrderedSub());
    putString(item, OrderDdbConstants.FIELD_PRODUCT_OWNER_SUB, order.getProductOwnerSub());
    putString(item, OrderDdbConstants.FIELD_PRODUCT_OWNER_NICKNAME, order.getProductOwnerNickname());
    putString(item, OrderDdbConstants.FIELD_PRODUCT_COVER_IMAGE_KEY, order.getProductCoverImageKey());
    putString(item, OrderDdbConstants.FIELD_PRODUCT_NAME, order.getProductName());
    putString(item, OrderDdbConstants.FIELD_PRODUCT_DESCRIPTION, order.getProductDescription());
    putString(item, OrderDdbConstants.FIELD_IDEMPOTENCY_KEY, order.getIdempotencyKey());
    putString(item, OrderDdbConstants.FIELD_PAYMENT_PROVIDER, order.getPaymentProvider());
    putString(item, OrderDdbConstants.FIELD_PAYMENT_METHOD, order.getPaymentMethod());
    putInstant(item, OrderDdbConstants.FIELD_CANCELLED_AT, order.getCancelledAt());
    putString(
        item,
        OrderDdbConstants.FIELD_CANCEL_REASON,
        order.getCancelReason() == null ? null : order.getCancelReason().getCode());
    putBoolean(item, OrderDdbConstants.FIELD_IS_DELETED, order.getIsDeleted());
    putString(item, OrderDdbConstants.FIELD_RECIPIENT_NAME, order.getRecipientName());
    putString(item, OrderDdbConstants.FIELD_RECIPIENT_PHONE_NUMBER, order.getRecipientPhoneNumber());
    putString(item, OrderDdbConstants.FIELD_RECIPIENT_ADDRESS, order.getRecipientAddress());
    putString(item, OrderDdbConstants.FIELD_SHIPPING_MEMO, order.getShippingMemo());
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

    String id = stringValue(attrs, OrderDdbConstants.FIELD_ID);
    if (id == null || id.isBlank()) {
      throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
    }

    return Order.Builder.builder()
        .id(id)
        .orderType(orderTypeValue(attrs, OrderDdbConstants.FIELD_ORDER_TYPE))
        .productId(stringValue(attrs, OrderDdbConstants.FIELD_PRODUCT_ID))
        .price(decimalValue(attrs, OrderDdbConstants.FIELD_PRICE))
        .totalPrice(decimalValue(attrs, OrderDdbConstants.FIELD_TOTAL_PRICE))
        .quantity(longValue(attrs, OrderDdbConstants.FIELD_QUANTITY))
        .status(statusValue(attrs, OrderDdbConstants.FIELD_STATUS))
        .createdAt(instantEpochMillisValue(attrs, OrderDdbConstants.FIELD_CREATED_AT))
        .updatedAt(instantEpochMillisValue(attrs, OrderDdbConstants.FIELD_UPDATED_AT))
        .paidAt(instantEpochMillisValue(attrs, OrderDdbConstants.FIELD_PAID_AT))
        .ver(longValue(attrs, OrderDdbConstants.FIELD_VER))
        .orderedSub(stringValue(attrs, OrderDdbConstants.FIELD_ORDERED_SUB))
        .productOwnerSub(stringValue(attrs, OrderDdbConstants.FIELD_PRODUCT_OWNER_SUB))
        .productOwnerNickname(stringValue(attrs, OrderDdbConstants.FIELD_PRODUCT_OWNER_NICKNAME))
        .productCoverImageKey(stringValue(attrs, OrderDdbConstants.FIELD_PRODUCT_COVER_IMAGE_KEY))
        .productName(stringValue(attrs, OrderDdbConstants.FIELD_PRODUCT_NAME))
        .productDescription(stringValue(attrs, OrderDdbConstants.FIELD_PRODUCT_DESCRIPTION))
        .idempotencyKey(stringValue(attrs, OrderDdbConstants.FIELD_IDEMPOTENCY_KEY))
        .paymentProvider(stringValue(attrs, OrderDdbConstants.FIELD_PAYMENT_PROVIDER))
        .paymentMethod(stringValue(attrs, OrderDdbConstants.FIELD_PAYMENT_METHOD))
        .cancelledAt(instantEpochMillisValue(attrs, OrderDdbConstants.FIELD_CANCELLED_AT))
        .cancelReason(cancelReasonValue(attrs, OrderDdbConstants.FIELD_CANCEL_REASON))
        .isDeleted(boolValue(attrs, OrderDdbConstants.FIELD_IS_DELETED, false))
        .recipientName(stringValue(attrs, OrderDdbConstants.FIELD_RECIPIENT_NAME))
        .recipientPhoneNumber(stringValue(attrs, OrderDdbConstants.FIELD_RECIPIENT_PHONE_NUMBER))
        .recipientAddress(stringValue(attrs, OrderDdbConstants.FIELD_RECIPIENT_ADDRESS))
        .shippingMemo(stringValue(attrs, OrderDdbConstants.FIELD_SHIPPING_MEMO))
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

  protected static Instant instantEpochMillisValue(Map<String, AttributeValue> item, String fieldName) {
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

  private static void putDecimal(Map<String, AttributeValue> item, String fieldName, BigDecimal value) {
    AttributeValue attr = decimalAttr(value);
    if (attr != null) item.put(fieldName, attr);
  }

  private static void putInstant(Map<String, AttributeValue> item, String fieldName, Instant value) {
    AttributeValue attr = instantEpochMillisAttr(value);
    if (attr != null) item.put(fieldName, attr);
  }

  private static void putBoolean(Map<String, AttributeValue> item, String fieldName, Boolean value) {
    AttributeValue attr = boolAttr(value);
    if (attr != null) item.put(fieldName, attr);
  }
}

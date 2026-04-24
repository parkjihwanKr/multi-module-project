package com.memecommerce.order.infra.mapper;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderTerminationReason;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.constants.OrderDdbConstants;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public abstract class OrderItemMapper {
  protected OrderItemMapper() {}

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

  protected static OrderTerminationReason cancelReasonValue(
      Map<String, AttributeValue> item, String fieldName) {
    String cancelReasonCode = stringValue(item, fieldName);
    return cancelReasonCode == null ? null : OrderTerminationReason.fromCode(cancelReasonCode);
  }
}

package com.memecommerce.cart.infra.ddb.mapper;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.domain.entity.CartItemType;
import com.memecommerce.cart.domain.entity.CartStatus;
import com.memecommerce.cart.infra.ddb.schema.CartDdbConstants;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class CartItemMapper {
  private CartItemMapper() {}

  public static Map<String, AttributeValue> toItem(Cart cart){
    Map<String, AttributeValue> item = new HashMap<>();
    putString(item, CartDdbConstants.FIELD_ID, cart.getId());
    putString(item, CartDdbConstants.FIELD_USER_SUB, cart.getUserSub());
    putString(item, CartDdbConstants.FIELD_ITEM_TYPE, cart.getItemType().getCode());
    putString(item, CartDdbConstants.FIELD_ITEM_ID, cart.getItemId());
    putString(item, CartDdbConstants.FIELD_USER_TARGET_KEY, userTargetKey(cart));
    putString(item, CartDdbConstants.FIELD_TITLE, cart.getTitle());
    putString(item, CartDdbConstants.FIELD_THUMBNAIL_IMAGE_KEY, cart.getThumbnailImageKey());
    putDecimal(item, CartDdbConstants.FIELD_UNIT_PRICE, cart.getUnitPrice());
    putBoolean(item, CartDdbConstants.FIELD_SELECTED, cart.isSelected());
    putInstant(item, CartDdbConstants.FIELD_CREATED_AT, cart.getCreatedAt());
    putInstant(item, CartDdbConstants.FIELD_UPDATED_AT, cart.getUpdatedAt());
    putNumber(item, CartDdbConstants.FIELD_VER, cart.getVer());
    putString(item, CartDdbConstants.FIELD_STATUS, cart.getStatus().name());
    putString(item, CartDdbConstants.FIELD_CHECKOUT_ORDER_ID, cart.getCheckoutOrderId());
    return item;
  }

  public static Cart toDomain(Map<String, AttributeValue> item) {
    return Cart.builder()
        .id(stringValue(item, CartDdbConstants.FIELD_ID))
        .userSub(stringValue(item, CartDdbConstants.FIELD_USER_SUB))
        .itemType(CartItemType.from(stringValue(item, CartDdbConstants.FIELD_ITEM_TYPE)))
        .itemId(stringValue(item, CartDdbConstants.FIELD_ITEM_ID))
        .title(stringValue(item, CartDdbConstants.FIELD_TITLE))
        .thumbnailImageKey(stringValue(item, CartDdbConstants.FIELD_THUMBNAIL_IMAGE_KEY))
        .unitPrice(decimalValue(item, CartDdbConstants.FIELD_UNIT_PRICE))
        .selected(booleanValue(item, CartDdbConstants.FIELD_SELECTED, true))
        .createdAt(instantValue(item, CartDdbConstants.FIELD_CREATED_AT))
        .updatedAt(instantValue(item, CartDdbConstants.FIELD_UPDATED_AT))
        .ver(longObjectValue(item, CartDdbConstants.FIELD_VER))
        .status(statusValue(item))
        .checkoutOrderId(stringValue(item, CartDdbConstants.FIELD_CHECKOUT_ORDER_ID))
        .build();
  }

  private static void putString(Map<String, AttributeValue> item, String key, String value) {
    if (value == null) return;
    item.put(key, AttributeValue.fromS(value));
  }

  private static String userTargetKey(Cart cart) {
    if (cart.getItemType() == null || cart.getItemId() == null || cart.getItemId().isBlank()) {
      return null;
    }
    return cart.getItemType().getCode() + "#" + cart.getItemId();
  }

  private static void putNumber(Map<String, AttributeValue> item, String key, long value) {
    item.put(key, AttributeValue.fromN(Long.toString(value)));
  }

  private static void putNumber(Map<String, AttributeValue> item, String key, Long value) {
    if (value == null) return;
    item.put(key, AttributeValue.fromN(Long.toString(value)));
  }

  private static void putDecimal(Map<String, AttributeValue> item, String key, BigDecimal value) {
    if (value == null) return;
    item.put(key, AttributeValue.fromN(value.toPlainString()));
  }

  private static void putBoolean(Map<String, AttributeValue> item, String key, boolean value) {
    item.put(key, AttributeValue.fromBool(value));
  }

  private static void putInstant(Map<String, AttributeValue> item, String key, Instant value) {
    if (value == null) return;
    item.put(key, AttributeValue.fromN(Long.toString(value.toEpochMilli())));
  }

  private static String stringValue(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    return value == null ? null : value.s();
  }

  private static long longValue(Map<String, AttributeValue> item, String key) {
    Long value = longObjectValue(item, key);
    return value == null ? 0L : value;
  }

  private static Long longObjectValue(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null || value.n() == null) return null;
    return Long.parseLong(value.n());
  }

  private static BigDecimal decimalValue(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null || value.n() == null) return BigDecimal.ZERO;
    return new BigDecimal(value.n());
  }

  private static boolean booleanValue(Map<String, AttributeValue> item, String key, boolean fallback) {
    AttributeValue value = item.get(key);
    return value == null || value.bool() == null ? fallback : Boolean.TRUE.equals(value.bool());
  }

  private static CartStatus statusValue(Map<String, AttributeValue> item) {
    String value = stringValue(item, CartDdbConstants.FIELD_STATUS);
    return value == null ? CartStatus.ACTIVE : CartStatus.valueOf(value);
  }


  private static Instant instantValue(Map<String, AttributeValue> item, String key) {
    Long value = longObjectValue(item, key);
    return value == null ? null : Instant.ofEpochMilli(value);
  }
}

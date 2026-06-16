package com.memecommerce.cart.infra.mapper;

import com.memecommerce.cart.domain.entity.CartSummary;
import com.memecommerce.cart.infra.constant.CartDdbConstants;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class CartSummaryMapper {
  private CartSummaryMapper() {}

  public static Map<String, AttributeValue> toItem(CartSummary summary) {
    Map<String, AttributeValue> item = new HashMap<>();
    putString(item, CartDdbConstants.FIELD_ID, summary.getId());
    putString(item, CartDdbConstants.FIELD_USER_SUB, summary.getUserSub());
    putNumber(item, CartDdbConstants.FIELD_TOTAL_COUNT, summary.getTotalCount());
    putInstant(item, CartDdbConstants.FIELD_CREATED_AT, summary.getCreatedAt());
    putInstant(item, CartDdbConstants.FIELD_UPDATED_AT, summary.getUpdatedAt());
    return item;
  }

  public static CartSummary toDomain(Map<String, AttributeValue> item) {
    return CartSummary.Builder.builder()
        .id(stringValue(item, CartDdbConstants.FIELD_ID))
        .userSub(stringValue(item, CartDdbConstants.FIELD_USER_SUB))
        .totalCount(intValue(item, CartDdbConstants.FIELD_TOTAL_COUNT))
        .createdAt(instantValue(item, CartDdbConstants.FIELD_CREATED_AT))
        .updatedAt(instantValue(item, CartDdbConstants.FIELD_UPDATED_AT))
        .build();
  }

  private static void putString(Map<String, AttributeValue> item, String key, String value) {
    if (value == null) return;
    item.put(key, AttributeValue.fromS(value));
  }

  private static void putNumber(Map<String, AttributeValue> item, String key, int value) {
    item.put(key, AttributeValue.fromN(Integer.toString(value)));
  }

  private static void putInstant(Map<String, AttributeValue> item, String key, Instant value) {
    if (value == null) return;
    item.put(key, AttributeValue.fromN(Long.toString(value.toEpochMilli())));
  }

  private static String stringValue(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    return value == null ? null : value.s();
  }

  private static int intValue(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null || value.n() == null) return 0;
    return Integer.parseInt(value.n());
  }

  private static Instant instantValue(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null || value.n() == null) return null;
    return Instant.ofEpochMilli(Long.parseLong(value.n()));
  }
}

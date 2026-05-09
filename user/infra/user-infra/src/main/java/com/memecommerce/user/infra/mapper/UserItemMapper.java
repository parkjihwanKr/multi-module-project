package com.memecommerce.user.infra.mapper;

import static com.memecommerce.user.infra.mapper.UserDdbAttributeValues.s;

import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public abstract class UserItemMapper {
  protected UserItemMapper() {}

  protected static String stringValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue value = item.get(fieldName);
    if (value == null || value.s() == null || value.s().isBlank()) {
      return null;
    }
    return value.s();
  }

  protected static Integer integerValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue value = item.get(fieldName);
    if (value == null || value.n() == null || value.n().isBlank()) {
      return null;
    }
    return Integer.valueOf(value.n());
  }

  protected static Long longValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue value = item.get(fieldName);
    if (value == null || value.n() == null || value.n().isBlank()) {
      return null;
    }
    return Long.valueOf(value.n());
  }

  protected static boolean booleanValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue value = item.get(fieldName);
    return value != null && Boolean.TRUE.equals(value.bool());
  }

  protected static Instant instantValue(Map<String, AttributeValue> item, String fieldName) {
    Long epochMillis = longValue(item, fieldName);
    return epochMillis == null ? null : Instant.ofEpochMilli(epochMillis);
  }

  @SafeVarargs
  protected static <T> T firstNonNull(T... values) {
    for (T value : values) {
      if (value != null) {
        return value;
      }
    }
    return null;
  }


  private static void putIfHasText(Map<String, AttributeValue> item, String key, String value) {
    if (hasText(value)) {
      item.put(key, s(value));
    }
  }

  private static boolean hasText(String value) {
    return value != null && !value.isBlank();
  }
}

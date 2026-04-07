package com.memecommerce.meme.infra.mapper;

import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public abstract class MemeItemMapper {
  protected static String getString(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null || value.s() == null || value.s().isBlank()) {
      return null;
    }
    return value.s();
  }

  protected static Boolean getNullableBoolean(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null || value.bool() == null) {
      return null;
    }
    return value.bool();
  }

  protected static boolean getBoolean(
      Map<String, AttributeValue> item,
      String key,
      boolean defaultValue) {

    Boolean value = getNullableBoolean(item, key);
    return value == null ? defaultValue : value;
  }

  protected static Long getLong(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null || value.n() == null || value.n().isBlank()) {
      return null;
    }
    return Long.parseLong(value.n());
  }

  protected static Instant getInstantEpochMillis(Map<String, AttributeValue> item, String key) {
    Long value = getLong(item, key);
    if (value == null) {
      return null;
    }
    return Instant.ofEpochMilli(value);
  }

  protected static String emptyToNull(String value) {
    return value == null || value.isBlank() ? null : value;
  }

  protected static String nullToEmpty(String value) {
    return value == null ? "" : value;
  }
}
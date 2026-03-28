package com.memecommerce.emoji.infra.mapper;

import java.time.Instant;
import java.util.Map;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class EmojiItemMapper {
  public static String getString(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null) {
      return null;
    }
    return value.s();
  }

  public static Boolean getBoolean(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null || value.bool() == null) {
      return null;
    }
    return value.bool();
  }

  public static Long getLong(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null || value.n() == null || value.n().isBlank()) {
      return null;
    }
    return Long.parseLong(value.n());
  }

  public static Instant getInstant(Map<String, AttributeValue> item, String key) {
    String value = getString(item, key);
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("필수 Instant 값이 없습니다. key=" + key);
    }
    return Instant.parse(value);
  }

  public static Instant getInstantOrNull(Map<String, AttributeValue> item, String key) {
    String value = getString(item, key);
    if (value == null || value.isBlank()) return null;
    return Instant.parse(value);
  }

  public static String emptyToNull(String value) {
    return value == null || value.isBlank() ? null : value;
  }

  public static String nullToEmpty(String value) {
    return value == null ? "" : value;
  }
}
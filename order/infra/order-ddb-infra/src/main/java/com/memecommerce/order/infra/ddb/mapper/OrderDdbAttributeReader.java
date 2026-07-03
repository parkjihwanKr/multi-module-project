package com.memecommerce.order.infra.ddb.mapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class OrderDdbAttributeReader {
  private OrderDdbAttributeReader() {}

  public static String readS(Map<String, AttributeValue> attrs, String key) {
    AttributeValue value = attrs == null ? null : attrs.get(key);
    if (value == null || Boolean.TRUE.equals(value.nul())) {
      return null;
    }
    String s = value.s();
    return (s == null || s.isBlank()) ? null : s.trim();
  }

  public static Long readLong(Map<String, AttributeValue> attrs, String key) {
    AttributeValue value = attrs == null ? null : attrs.get(key);
    if (value == null || Boolean.TRUE.equals(value.nul())) {
      return null;
    }

    String n = value.n();
    if (n != null && !n.isBlank()) {
      return Long.parseLong(n);
    }

    String s = value.s();
    if (s != null && !s.isBlank()) {
      try {
        return Long.parseLong(s);
      } catch (NumberFormatException ignored) {
        return null;
      }
    }

    return null;
  }

  public static Boolean readBool(Map<String, AttributeValue> attrs, String key) {
    AttributeValue value = attrs == null ? null : attrs.get(key);
    if (value == null || Boolean.TRUE.equals(value.nul())) {
      return null;
    }
    if (value.bool() != null) {
      return value.bool();
    }

    String s = value.s();
    return (s == null || s.isBlank()) ? null : Boolean.parseBoolean(s);
  }

  public static Instant readInstantEpochMillis(Map<String, AttributeValue> attrs, String key) {
    Long epochMillis = readLong(attrs, key);
    if (epochMillis != null) {
      return Instant.ofEpochMilli(epochMillis);
    }

    AttributeValue value = attrs == null ? null : attrs.get(key);
    String s = value == null ? null : value.s();
    return (s == null || s.isBlank()) ? null : Instant.parse(s);
  }

  public static BigDecimal readBigDecimal(Map<String, AttributeValue> attrs, String key) {
    AttributeValue value = attrs == null ? null : attrs.get(key);
    if (value == null || Boolean.TRUE.equals(value.nul())) {
      return null;
    }

    String n = value.n();
    if (n != null && !n.isBlank()) {
      return new BigDecimal(n);
    }

    String s = value.s();
    if (s != null && !s.isBlank()) {
      return new BigDecimal(s);
    }

    return null;
  }
}

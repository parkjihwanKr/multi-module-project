package com.memecommerce.payment.infra.mapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class PaymentDdbAttributeReader {
  private PaymentDdbAttributeReader() {}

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
      return Long.parseLong(s);
    }

    return null;
  }

  public static Instant readInstantEpochMillis(Map<String, AttributeValue> attrs, String key) {
    Long epochMillis = readLong(attrs, key);
    return epochMillis == null ? null : Instant.ofEpochMilli(epochMillis);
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

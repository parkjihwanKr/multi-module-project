package com.memecommerce.notifcation.infra.mapper;

import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class NotificationItemMapper {
  public static void putString(Map<String, AttributeValue> item, String key, String value) {
    if (value != null && !value.isBlank()) {
      item.put(key, AttributeValue.fromS(value));
    }
  }

  public static void putInstant(Map<String, AttributeValue> item, String key, Instant value) {
    if (value != null) {
      item.put(key, AttributeValue.fromN(Long.toString(value.toEpochMilli())));
    }
  }
}

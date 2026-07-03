package com.memecommerce.order.port.stream.event.usecase.record;

import java.util.Map;

public record OrderOutboxStreamRecord(
    String id,
    String orderId,
    String type,
    String status,
    Map<String, Object> payload,
    Long createdAt
) {

  public static OrderOutboxStreamRecord of(
      String id,
      String orderId,
      String type,
      String status,
      Map<String, Object> payload,
      Long createdAt) {
    return new OrderOutboxStreamRecord(
        id,
        orderId,
        type,
        status,
        payload,
        createdAt);
  }
}
package com.memecommerce.promotion.port.stream.event.usecase.record;

import java.util.Map;

public record PromotionOutboxStreamRecord(
    String id,
    String promotionId,
    String type,
    String status,
    Map<String, Object> payload,
    Long createdAt
) {

  public static PromotionOutboxStreamRecord of(
      String id,
      String promotionId,
      String type,
      String status,
      Map<String, Object> payload,
      Long createdAt) {
    return new PromotionOutboxStreamRecord(
        id,
        promotionId,
        type,
        status,
        payload,
        createdAt);
  }
}
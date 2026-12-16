package com.memecommerce.commerce.metric.domain;

public enum CommerceMetricType {
  PRODUCT,
  EMOJI,
  MEME_EMOJI,
  EMOJI_PACK,
  MEME_EMOJI_PACK,
  PROMOTION;

  public static CommerceMetricType from(String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("targetType is required");
    }
    return valueOf(value.trim().toUpperCase().replace('-', '_'));
  }
}

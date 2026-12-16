package com.memecommerce.payment.port.export.usecase.query;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GetPaymentQuery {
  // Promotion, Product, MemeEmoji, Emoji ...
  private final String targetItemId;
  private final String paymentKeyId;

  public GetPaymentQuery(String targetItemId, String paymentKeyId) {
    this.targetItemId = targetItemId;
    this.paymentKeyId = paymentKeyId;
  }

  public static GetPaymentQuery of(String itemType, String targetItemId, String paymentKeyId) {
    return GetPaymentQuery.builder()
        .targetItemId(getTargetItemId(itemType, targetItemId))
        .paymentKeyId(paymentKeyId)
        .build();
  }

  public static String getTargetItemId(String itemType, String targetItemId) {
    return getDomainType(itemType) + targetItemId;
  }

  private static String getDomainType(String itemType) {
    return switch (itemType) {
      case "product" -> "PRODUCT#";
      case "promotion" -> "PROMOTION#";
      case "emoji" -> "EMOJI#";
      case "meme-emoji" -> "MEME_EMOJI#";
      default -> throw new IllegalArgumentException("지원하지 않는 도메인 타입입니다.");
    };
  }
}

package com.memecommerce.payment.port.export.usecase.query;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GetPaymentQuery {
  // Promotion, Product, MemeEmoji, Emoji ...
  private final String itemTargetId;
  private final String paymentKeyId;

  public GetPaymentQuery(String itemTargetId, String paymentKeyId){
    this.itemTargetId = itemTargetId;
    this.paymentKeyId = paymentKeyId;
  }

  public static GetPaymentQuery of(String itemType, String itemTargetId, String paymentKeyId){
    return GetPaymentQuery.builder()
        .itemTargetId(getItemTargetId(itemType, itemTargetId))
        .paymentKeyId(paymentKeyId)
        .build();
  }

  public static String getItemTargetId(String itemType, String itemTargetId){
    return getDomainType(itemType) + itemTargetId;
  }

  private static String getDomainType(String itemType){
    return switch (itemType) {
      case "product" -> "PRODUCT#";
      case "promotion" -> "PROMOTION#";
      case "emoji" -> "EMOJI#";
      case "meme-emoji" -> "MEME_EMOJI#";
      default -> throw new IllegalArgumentException("지원하지 않는 타입입니다.");
    };
  }
}

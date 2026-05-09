package com.memecommerce.promotion.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CompletePromotionPaymentRequest {
  private final String sub;
  private final String id;
  private final String paymentKeyId;

  @Builder
  private CompletePromotionPaymentRequest(String sub, String id, String paymentKeyId) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.paymentKeyId = ValidationAssert.trimToNull(paymentKeyId);
  }

  public static CompletePromotionPaymentRequest of(String sub, String id, String paymentKeyId) {
    return CompletePromotionPaymentRequest.builder()
        .sub(sub)
        .id(id)
        .paymentKeyId(paymentKeyId)
        .build();
  }
}

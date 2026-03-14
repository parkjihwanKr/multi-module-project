package com.memecommerce.payment.port.usecase.query;


import com.memecommerce.common.domain.DomainAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UpdatePaymentQuery {
  private final String orderId;
  private final String productId;
  // 서버에 저장된 필드 명
  private final String paymentKeyId;
  private final String paymentIntentId;

  public UpdatePaymentQuery(
      String orderId, String productId, String paymentKeyId, String paymentIntentId){
    DomainAssert.requireNonNull("orderId", orderId);
    DomainAssert.requireNonNull("productId", productId);
    DomainAssert.requireNonNull("paymentKeyId", paymentKeyId);
    DomainAssert.requireNonNull("paymentIntentId", paymentIntentId);
    this.orderId = orderId;
    this.productId = productId;
    this.paymentKeyId = paymentKeyId;
    this.paymentIntentId = paymentIntentId;
  }

  public static UpdatePaymentQuery of(
      String orderId, String productId, String paymentKeyId, String paymentIntentId){
    return UpdatePaymentQuery.builder()
        .orderId(orderId)
        .productId(productId)
        .paymentKeyId(paymentKeyId)
        .paymentIntentId(paymentIntentId)
        .build();
  }
}

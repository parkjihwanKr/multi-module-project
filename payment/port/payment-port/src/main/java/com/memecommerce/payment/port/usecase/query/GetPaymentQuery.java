package com.memecommerce.payment.port.usecase.query;

import com.memecommerce.common.domain.DomainAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GetPaymentQuery {
  private final String orderId;
  private final String productId;
  // 서버에 저장된 필드 명
  private final String paymentKeyId;

  public GetPaymentQuery(
      String orderId, String productId, String paymentKeyId){
    DomainAssert.requireNonNull("orderId", orderId);
    DomainAssert.requireNonNull("productId", productId);

    // GetPaymentQuery안에서 paymentKeyId를 입력을 못 하는 가능성이 존재해서 주석 처리
    // DomainAssert.requireNonNull("paymentKeyId", paymentKeyId);
    this.orderId = orderId;
    this.productId = productId;
    this.paymentKeyId = paymentKeyId;
  }

  public static GetPaymentQuery of(
      String orderId, String productId, String paymentKeyId){
    return GetPaymentQuery.builder()
        .orderId(orderId)
        .productId(productId)
        .paymentKeyId(paymentKeyId)
        .build();
  }
}

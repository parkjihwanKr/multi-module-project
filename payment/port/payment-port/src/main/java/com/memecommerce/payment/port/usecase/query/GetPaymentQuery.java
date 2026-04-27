package com.memecommerce.payment.port.usecase.query;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GetPaymentQuery {
  private final String orderId;
  private final String productId;
  private final String paymentKeyId;

  public GetPaymentQuery(
      String orderId, String productId, String paymentKeyId){
    ValidationAssert.requireNonBlank("orderId", orderId);
    ValidationAssert.requireNonBlank("productId", productId);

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

package com.memecommerce.payment.port.usecase.query;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GetPaymentQuery {
  private final String orderId;
  private final String itemTargetId;
  private final String paymentKeyId;

  public GetPaymentQuery(
      String orderId, String itemTargetId, String paymentKeyId){
    ValidationAssert.requireNonBlank("orderId", orderId);
    ValidationAssert.requireNonBlank("itemTargetId", itemTargetId);

    this.orderId = orderId;
    this.itemTargetId = itemTargetId;
    this.paymentKeyId = paymentKeyId;
  }

  public static GetPaymentQuery of(
      String orderId, String itemTargetId, String paymentKeyId){
    return GetPaymentQuery.builder()
        .orderId(orderId)
        .itemTargetId(itemTargetId)
        .paymentKeyId(paymentKeyId)
        .build();
  }
}

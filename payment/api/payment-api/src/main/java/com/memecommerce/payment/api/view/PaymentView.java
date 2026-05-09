package com.memecommerce.payment.api.view;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PaymentView {

  private String productId;
  private String orderId;
  private String paymentKey;
  private String amount;
  private String orderStatus;
  private String approvedAt;
  private String paymentMethod;

//  public static PaymentView toView(Payment payment){
//    return PaymentView.builder()
//        .productId(payment.getProductId())
//        .orderId(payment.getOrderId())
//        .paymentKey(payment.getPaymentKeyId())
//        .amount(payment.getAmount())
//        .build();
//  }
}

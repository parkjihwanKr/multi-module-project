package com.memecommerce.payment.api.converter;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.payment.domain.entity.Payment;
import java.math.BigDecimal;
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
  private BigDecimal amount;
  private String orderStatus;

  public static PaymentView toView(Payment payment){
    return PaymentView.builder()
        .productId(payment.getProductId())
        .orderId(payment.getOrderId())
        .orderStatus(OrderStatus.PAID.getCode())
        .paymentKey(payment.getPaymentKeyId())
        .amount(payment.getTotalPrice())
        .build();
  }
}

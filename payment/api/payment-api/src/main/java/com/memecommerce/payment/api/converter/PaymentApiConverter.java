package com.memecommerce.payment.api.converter;

import com.memecommerce.order.port.spec.OrderSpec;
import com.memecommerce.payment.domain.converter.PaymentConfirmSpec;
import java.math.BigDecimal;

public class PaymentApiConverter {

  private PaymentApiConverter(){}
  public static PaymentConfirmSpec toConfirmSpec(
      String orderId, String productId, String provider,
      String paymentKey, String idempotencyKey, BigDecimal productPrice,
      Long productQuantity, BigDecimal totalPrice, String currency){
    return PaymentConfirmSpec.builder()
        .orderId(orderId)
        .productId(productId)
        .provider(provider)
        .paymentKey(paymentKey)
        .idempotencyKey(idempotencyKey)
        .productPrice(productPrice)
        .productQuantity(productQuantity)
        .totalPrice(totalPrice)
        .currency(currency)
        .build();
  }

  public static OrderSpec.Payment toOrderPaymentSpec(
      PaymentConfirmSpec spec){
    return OrderSpec.Payment.builder()
        .orderId(spec.getOrderId())
        .productId(spec.getProductId())
        .totalPrice(spec.getTotalPrice())
        .build();
  }
}

package com.memecommerce.payment.api.converter;

import com.memecommerce.payment.api.dto.PaymentRequestDto.CreateOneDto;
import com.memecommerce.payment.api.view.PaymentView;
import com.memecommerce.payment.port.usecase.request.ConfirmPaymentRequest;
import com.memecommerce.payment.port.usecase.response.ConfirmTossPaymentResponse;

public class PaymentApiConverter {

  private PaymentApiConverter(){}

  public static ConfirmPaymentRequest toConfirmRequest(
      CreateOneDto dto, String orderId, String provider){
    return ConfirmPaymentRequest.builder()
        .orderId(orderId)
        .paymentKey(dto.getTossPaymentConfirmDto().getPaymentKey())
        .idempotencyKey(dto.getTossPaymentConfirmDto().getIdempotencyKey())
        .amount(dto.getTossPaymentConfirmDto().getAmount())
        .currency(dto.getTossPaymentConfirmDto().getCurrency())
        .provider(provider)
        .build();
  }

  public static PaymentView toView(ConfirmTossPaymentResponse response){
    return PaymentView.builder()
        .orderId(response.getOrderId())
        .paymentKey(response.getPaymentId())
        .amount(response.getPrice())
        .orderStatus(response.getOrderStatus())
        .approvedAt(response.getApprovedAt())
        .paymentMethod(response.getPaymentMethod())
        .build();
  }
}

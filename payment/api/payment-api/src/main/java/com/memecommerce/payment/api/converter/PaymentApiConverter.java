package com.memecommerce.payment.api.converter;

import com.memecommerce.payment.api.dto.PaymentRequestDto.CreateOneDto;
import com.memecommerce.payment.api.view.PaymentView;
import com.memecommerce.payment.port.usecase.command.ConfirmPaymentCommand;
import com.memecommerce.payment.port.usecase.result.ConfirmTossPaymentResult;

public class PaymentApiConverter {

  private PaymentApiConverter(){}

  public static ConfirmPaymentCommand toConfirmCommand(
      CreateOneDto dto, String orderId, String provider){
    return ConfirmPaymentCommand.builder()
        .orderId(orderId)
        .paymentKey(dto.getTossPaymentConfirmDto().getPaymentKey())
        .idempotencyKey(dto.getTossPaymentConfirmDto().getIdempotencyKey())
        .amount(dto.getTossPaymentConfirmDto().getAmount())
        .currency(dto.getTossPaymentConfirmDto().getCurrency())
        .provider(provider)
        .build();
  }

  public static PaymentView toView(ConfirmTossPaymentResult result){
    return PaymentView.builder()
        //.productId(payment.getProductId())
        //.orderId(payment.getOrderId())
        //.paymentKey(payment.getPaymentKeyId())
        //.amount(payment.getTotalPrice())
        .build();
  }
}

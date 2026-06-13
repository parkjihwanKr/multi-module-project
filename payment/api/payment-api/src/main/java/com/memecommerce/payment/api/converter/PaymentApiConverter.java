package com.memecommerce.payment.api.converter;

import com.memecommerce.payment.api.dto.PaymentRequestDto.ConfirmDto;
import com.memecommerce.payment.port.usecase.PaymentOutboundConstants;
import com.memecommerce.payment.port.usecase.request.ConfirmOrderPaymentRequest;

public class PaymentApiConverter {

  private PaymentApiConverter(){}

  public static ConfirmOrderPaymentRequest toConfirmOrderRequest(
      ConfirmDto dto, String sub, String uuidIdemKey){
    return ConfirmOrderPaymentRequest.of(
        dto.getOrderId(),
        sub,
        uuidIdemKey,
        PaymentOutboundConstants.PROVIDER_TOSS,
        dto.getPaymentKey(),
        dto.getAmount(),
        dto.getCurrency());
  }
}

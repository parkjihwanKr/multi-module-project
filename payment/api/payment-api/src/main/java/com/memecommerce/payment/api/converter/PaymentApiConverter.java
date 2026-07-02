package com.memecommerce.payment.api.converter;

import com.memecommerce.payment.api.dto.PaymentRequestDto.ConfirmDto;
import com.memecommerce.payment.contract.usecase.request.ConfirmTargetPaymentRequest;
import java.math.BigDecimal;

public class PaymentApiConverter {
  private PaymentApiConverter() {}

  public static ConfirmTargetPaymentRequest toConfirmTargetRequest(
      ConfirmDto dto, String sub, String uuidIdemKey) {
    return ConfirmTargetPaymentRequest.of(
        sub,
        dto.getTargetType(),
        dto.getTargetId(),
        dto.getTargetItemId(),
        dto.getProviderCode(),
        dto.getPaymentKey(),
        new BigDecimal(dto.getAmount()),
        dto.getQuantity(),
        uuidIdemKey,
        dto.getCurrency());
  }
}

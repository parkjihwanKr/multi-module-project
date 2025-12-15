package com.memecommerce.payment.port.service;

import com.memecommerce.payment.domain.converter.PaymentCancelSpec;
import com.memecommerce.payment.domain.converter.TossPaymentConfirmSpec;
import com.memecommerce.payment.domain.port.ProviderCancelResult;
import com.memecommerce.payment.domain.port.ProviderConfirmResult;
import java.math.BigDecimal;

public interface PaymentProviderServiceV1 {
  ProviderConfirmResult confirm(
      TossPaymentConfirmSpec spec, String orderId, BigDecimal totalPrcie);   // Toss든 Kakao든 동일 서명
  ProviderCancelResult cancel(PaymentCancelSpec spec);
}


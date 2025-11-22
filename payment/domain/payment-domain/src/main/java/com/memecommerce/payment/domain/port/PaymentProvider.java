package com.memecommerce.payment.domain.port;

import com.memecommerce.payment.domain.converter.PaymentCancelSpec;
import com.memecommerce.payment.domain.converter.PaymentConfirmSpec;

public interface PaymentProvider {
  ProviderConfirmResult confirm(PaymentConfirmSpec spec);   // Toss든 Kakao든 동일 서명
  ProviderCancelResult cancel(PaymentCancelSpec spec);
}


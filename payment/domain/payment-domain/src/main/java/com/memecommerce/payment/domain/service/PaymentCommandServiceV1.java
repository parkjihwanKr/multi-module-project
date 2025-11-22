package com.memecommerce.payment.domain.service;

import com.memecommerce.payment.domain.converter.PaymentConfirmSpec;
import com.memecommerce.payment.domain.entity.Payment;

public interface PaymentCommandServiceV1 {
  Payment confirmAndApply(PaymentConfirmSpec spec);
}

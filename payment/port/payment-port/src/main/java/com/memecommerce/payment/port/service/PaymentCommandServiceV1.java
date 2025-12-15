package com.memecommerce.payment.port.service;

import com.memecommerce.payment.domain.converter.PaymentConfirmSpec;
import com.memecommerce.payment.domain.entity.Payment;

public interface PaymentCommandServiceV1 {
  Payment confirmAndApply(PaymentConfirmSpec spec);
}

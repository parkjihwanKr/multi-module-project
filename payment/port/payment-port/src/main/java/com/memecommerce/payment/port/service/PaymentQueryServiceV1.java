package com.memecommerce.payment.port.service;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.port.usecase.query.GetPaymentQuery;

public interface PaymentQueryServiceV1 {
  Payment getByIdentityId(GetPaymentQuery query);
}

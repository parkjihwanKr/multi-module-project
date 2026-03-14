package com.memecommerce.payment.port.service;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.port.usecase.command.ConfirmApplyPaymentCommand;
import com.memecommerce.payment.port.usecase.projection.CreatePaymentProjection;
import com.memecommerce.payment.port.usecase.query.CreatePaymentQuery;

public interface PaymentQueryServiceV1 {
  Payment save(CreatePaymentQuery query);
}

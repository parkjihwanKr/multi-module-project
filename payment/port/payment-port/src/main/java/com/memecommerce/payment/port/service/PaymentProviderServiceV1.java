package com.memecommerce.payment.port.service;

import com.memecommerce.payment.port.usecase.command.provider.toss.CancelTossPaymentCommand;
import com.memecommerce.payment.port.usecase.command.provider.toss.ConfirmTossPaymentCommand;
import com.memecommerce.payment.domain.port.ProviderCancelResult;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.payment.port.usecase.result.provider.RefundProviderResult;

public interface PaymentProviderServiceV1 {
  ConfirmProviderResult confirm(ConfirmTossPaymentCommand command);   // Toss??Kakao???숈씪 ?쒕챸
  RefundProviderResult cancel(CancelTossPaymentCommand tossCommand);
}


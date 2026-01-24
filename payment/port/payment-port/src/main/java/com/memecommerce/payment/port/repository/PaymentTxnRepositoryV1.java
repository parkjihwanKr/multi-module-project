package com.memecommerce.payment.port.repository;

import com.memecommerce.payment.port.usecase.command.ConfirmTxnCommand;
import com.memecommerce.payment.port.usecase.result.ConfirmTxnResult;

public interface PaymentTxnRepositoryV1 {
  ConfirmTxnResult applyConfirmedPayment(ConfirmTxnCommand command);
}

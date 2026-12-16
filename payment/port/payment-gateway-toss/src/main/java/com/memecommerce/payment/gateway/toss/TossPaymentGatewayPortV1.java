package com.memecommerce.payment.gateway.toss;

import com.memecommerce.payment.gateway.toss.usecase.command.CancelTossPaymentCommand;
import com.memecommerce.payment.gateway.toss.usecase.command.ConfirmTossPaymentCommand;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.payment.port.usecase.result.provider.LookupProviderPaymentResult;
import com.memecommerce.payment.port.usecase.result.provider.RefundProviderResult;

public interface TossPaymentGatewayPortV1 {
  ConfirmProviderResult confirm(ConfirmTossPaymentCommand command);

  RefundProviderResult cancel(CancelTossPaymentCommand tossCommand);

  java.util.Optional<LookupProviderPaymentResult> lookup(String paymentKey);
}

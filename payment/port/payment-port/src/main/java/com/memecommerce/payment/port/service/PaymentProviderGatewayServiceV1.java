package com.memecommerce.payment.port.service;

import com.memecommerce.payment.port.usecase.command.ConfirmApplyProviderCommand;
import com.memecommerce.payment.port.usecase.command.RefundOrderProviderCommand;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.payment.port.usecase.result.provider.RefundProviderResult;

public interface PaymentProviderGatewayServiceV1 {
  ConfirmProviderResult confirmAndApply(ConfirmApplyProviderCommand command);
  RefundProviderResult refund(RefundOrderProviderCommand command);
}

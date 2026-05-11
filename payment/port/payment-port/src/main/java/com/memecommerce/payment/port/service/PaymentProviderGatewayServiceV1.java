package com.memecommerce.payment.port.service;

import com.memecommerce.payment.port.usecase.command.provider.ConfirmApplyProviderCommand;
import com.memecommerce.payment.port.usecase.command.provider.RefundOrderProviderCommand;
import com.memecommerce.payment.port.usecase.command.provider.RefundPromotionProviderCommand;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.payment.port.usecase.result.provider.RefundProviderResult;

public interface PaymentProviderGatewayServiceV1 {
  ConfirmProviderResult confirmAndApply(ConfirmApplyProviderCommand command);
  RefundProviderResult refund(RefundOrderProviderCommand command);
  RefundProviderResult refundPromotion(RefundPromotionProviderCommand command);
}

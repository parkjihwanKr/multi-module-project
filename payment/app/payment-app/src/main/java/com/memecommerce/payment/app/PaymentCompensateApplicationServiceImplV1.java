package com.memecommerce.payment.app;

import com.memecommerce.payment.contract.usecase.request.ConfirmTargetPaymentRequest;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.usecase.command.RefundOrderProviderCommand;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import java.math.BigDecimal;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentCompensateApplicationServiceImplV1 {
  private static final String PROVIDER_STATUS_DONE = "DONE";
  private static final String COMPENSATE_TARGET_REASON = "Target payment confirm process failed";

  private final Supplier<PaymentProviderGatewayServiceV1> paymentProviderGatewayServiceProvider;

  public void compensateConfirmTarget(
      ConfirmTargetPaymentRequest request,
      ConfirmProviderResult providerResult,
      RuntimeException failure) {
    if (!isProviderDone(providerResult)) {
      return;
    }

    try {
      paymentProviderGatewayServiceProvider
          .get()
          .refund(
              RefundOrderProviderCommand.builder()
                  .orderId(request.getTargetId())
                  .paymentKey(providerResult.getProviderPaymentKey())
                  .cancelReason(COMPENSATE_TARGET_REASON)
                  .provider(providerResult.getProvider())
                  .cancelAmount(BigDecimal.valueOf(providerResult.getAmount()))
                  .taxFreeAmount(null)
                  .idempotencyKey(
                      compensationIdempotencyKey(
                          "COMPENSATE_CONFIRM_TARGET", request.getIdempotencyKey()))
                  .build());
    } catch (RuntimeException compensateFailure) {
      failure.addSuppressed(compensateFailure);
    }
  }

  private boolean isProviderDone(ConfirmProviderResult providerResult) {
    return providerResult != null
        && PROVIDER_STATUS_DONE.equalsIgnoreCase(providerResult.getProviderStatus());
  }

  private String compensationIdempotencyKey(String processName, String clientIdempotencyKey) {
    return processName + ":" + clientIdempotencyKey;
  }
}

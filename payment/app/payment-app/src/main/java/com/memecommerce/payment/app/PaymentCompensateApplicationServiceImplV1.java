package com.memecommerce.payment.app;

import com.memecommerce.payment.port.app.PaymentCompensateApplicationServiceV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.usecase.command.provider.RefundOrderProviderCommand;
import com.memecommerce.payment.port.usecase.command.provider.RefundPromotionProviderCommand;
import com.memecommerce.payment.port.usecase.request.ConfirmOrderPaymentRequest;
import com.memecommerce.payment.port.usecase.request.ConfirmTargetPaymentRequest;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentCompensateApplicationServiceImplV1
    implements PaymentCompensateApplicationServiceV1 {
  private static final String PROVIDER_STATUS_DONE = "DONE";
  private static final String COMPENSATE_ORDER_REASON = "Order payment confirm process failed";
  private static final String COMPENSATE_TARGET_REASON = "Target payment confirm process failed";

  private final PaymentProviderGatewayServiceV1 paymentProviderGatewayService;

  @Override
  public void compensateConfirmOrder(
      ConfirmOrderPaymentRequest request,
      ConfirmProviderResult providerResult,
      RuntimeException failure) {
    if (!isProviderDone(providerResult)) {
      return;
    }

    try {
      paymentProviderGatewayService.refund(
          RefundOrderProviderCommand.builder()
              .orderId(request.getOrderId())
              .paymentKey(providerResult.getProviderPaymentKey())
              .cancelReason(COMPENSATE_ORDER_REASON)
              .provider(providerResult.getProvider())
              .cancelAmount(BigDecimal.valueOf(providerResult.getAmount()))
              .taxFreeAmount(null)
              .idempotencyKey(compensationIdempotencyKey(
                  "COMPENSATE_CONFIRM_ORDER", request.getIdempotencyKey()))
              .build());
    } catch (RuntimeException compensateFailure) {
      failure.addSuppressed(compensateFailure);
    }
  }

  @Override
  public void compensateConfirmTarget(
      ConfirmTargetPaymentRequest request,
      ConfirmProviderResult providerResult,
      RuntimeException failure) {
    if (!isProviderDone(providerResult)) {
      return;
    }

    try {
      paymentProviderGatewayService.refundPromotion(
          RefundPromotionProviderCommand.of(
              request.getTargetId(),
              providerResult.getProviderPaymentKey(),
              COMPENSATE_TARGET_REASON,
              providerResult.getProvider(),
              BigDecimal.valueOf(providerResult.getAmount()),
              null,
              compensationIdempotencyKey(
                  "COMPENSATE_CONFIRM_TARGET", request.getIdempotencyKey())));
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

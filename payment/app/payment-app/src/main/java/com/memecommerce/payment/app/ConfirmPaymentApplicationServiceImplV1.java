package com.memecommerce.payment.app;

import com.memecommerce.payment.app.policy.ConfirmPaymentPolicy;
import com.memecommerce.payment.contract.app.ConfirmPaymentApplicationServiceV1;
import com.memecommerce.payment.contract.usecase.request.ConfirmTargetPaymentRequest;
import com.memecommerce.payment.contract.usecase.response.ConfirmTargetPaymentResponse;
import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.usecase.command.ConfirmApplyProviderCommand;
import com.memecommerce.payment.port.usecase.command.CreateTargetPaymentCommand;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ConfirmPaymentApplicationServiceImplV1 implements ConfirmPaymentApplicationServiceV1 {
  private final ConfirmPaymentPolicy confirmPolicy;
  private final PaymentCommandServiceV1 paymentCommandService;
  private final PaymentProviderGatewayServiceV1 paymentProviderGatewayService;
  private final PaymentCompensateApplicationServiceImplV1 paymentCompensateApplicationService;

  @Override
  public ConfirmTargetPaymentResponse confirmTarget(ConfirmTargetPaymentRequest request) {
    // 1) PG 승인 요청
    ConfirmProviderResult providerResult =
        paymentProviderGatewayService.confirmAndApply(
            ConfirmApplyProviderCommand.of(
                request.getTargetId(),
                request.getItemTargetId(),
                request.getProviderCode(),
                request.getPaymentKey(),
                request.getIdempotencyKey(),
                request.getAmount(),
                request.getQuantity(),
                request.getCurrency()));

    try {
      // 2) PG 승인 결과 검증
      confirmPolicy.targetPlan(
          providerResult.getProviderStatus(), request.getAmount(), providerResult.getAmount());

      // 3) 대상 결제 저장
      Payment payment =
          paymentCommandService.createTarget(
              CreateTargetPaymentCommand.of(
                  request.getTargetType(),
                  request.getTargetId(),
                  request.getItemTargetId(),
                  request.getIdempotencyKey(),
                  request.getQuantity(),
                  providerResult.getProvider(),
                  BigDecimal.valueOf(providerResult.getAmount()),
                  providerResult.getCurrency(),
                  providerResult.getProviderPaymentKey(),
                  providerResult.getProviderStatus(),
                  providerResult.getMethod(),
                  providerResult.getApprovedAt(),
                  providerResult.getRawReceipt()));

      return ConfirmTargetPaymentResponse.of(
          payment.getId(),
          payment.getTargetType() == null ? null : payment.getTargetType().getCode(),
          payment.getTargetId(),
          payment.getItemTargetId(),
          payment.getPaymentIntentId(),
          payment.getAmount(),
          payment.getCurrency(),
          payment.getProvider() == null ? null : payment.getProvider().getCode(),
          payment.getPaymentKeyId(),
          providerResult.getProviderStatus(),
          providerResult.getMethod(),
          providerResult.getApprovedAt(),
          providerResult.getRawReceipt(),
          payment.getStatus() == null ? null : payment.getStatus().getCode());
    } catch (RuntimeException failure) {
      paymentCompensateApplicationService.compensateConfirmTarget(
          request, providerResult, failure);
      throw failure;
    }
  }
}

package com.memecommerce.payment.app;

import com.memecommerce.payment.domain.entity.PaymentProvider;
import com.memecommerce.payment.gateway.toss.TossPaymentGatewayPortV1;
import com.memecommerce.payment.gateway.toss.usecase.command.CancelTossPaymentCommand;
import com.memecommerce.payment.gateway.toss.usecase.command.ConfirmTossPaymentCommand;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.usecase.command.ConfirmApplyProviderCommand;
import com.memecommerce.payment.port.usecase.command.RefundOrderProviderCommand;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.payment.port.usecase.result.provider.LookupProviderPaymentResult;
import com.memecommerce.payment.port.usecase.result.provider.RefundProviderResult;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentProviderGatewayServiceImplV1 implements PaymentProviderGatewayServiceV1 {

  private final TossPaymentGatewayPortV1 tossPaymentGatewayPort;

  @Override
  public java.util.Optional<LookupProviderPaymentResult> lookup(
      String provider, String paymentKey) {
    return switch (PaymentProvider.from(provider)) {
      case TOSS -> tossPaymentGatewayPort.lookup(paymentKey);
      default -> throw new UnsupportedOperationException("지원하지 않는 결제 제공자입니다.");
    };
  }

  @Override
  public ConfirmProviderResult confirmAndApply(ConfirmApplyProviderCommand command) {
    // 1) provider 정규화
    PaymentProvider provider = PaymentProvider.from(command.getProvider());

    // 2) PG 승인 요청
    return callPG(provider, command);
  }

  @Override
  public RefundProviderResult refund(RefundOrderProviderCommand command) {
    // 1) provider 정규화
    PaymentProvider provider = PaymentProvider.from(command.getProvider());

    // 2) PG 환불 요청
    return callPG(provider, command);
  }

  private RefundProviderResult callPG(
      PaymentProvider provider, RefundOrderProviderCommand command) {
    RefundProviderResult refundProviderResult;
    switch (provider) {
      case TOSS -> {
        // 1) Toss 환불 command로 변환
        CancelTossPaymentCommand tossCommand = CancelTossPaymentCommand.from(command);

        // 2) Toss 환불 요청
        refundProviderResult = tossPaymentGatewayPort.cancel(tossCommand);
      }
      case KAKAO ->
          throw new UnsupportedOperationException(
              "Unsupported payment provider. KAKAO provider=" + provider);
      case NAVER ->
          throw new UnsupportedOperationException(
              "Unsupported payment provider. NAVER provider=" + provider);
      default ->
          throw new UnsupportedOperationException(
              "Unsupported payment provider. provider=" + provider);
    }
    return refundProviderResult;
  }

  private ConfirmProviderResult callPG(
      PaymentProvider provider, ConfirmApplyProviderCommand command) {
    ConfirmProviderResult confirmResult;
    switch (provider) {
      case TOSS -> {
        // 1) Toss 승인 command로 변환
        ConfirmTossPaymentCommand tossCommand = ConfirmTossPaymentCommand.from(command);

        // 2) Toss 승인 요청
        confirmResult = tossPaymentGatewayPort.confirm(tossCommand);
      }
      case KAKAO ->
          throw new UnsupportedOperationException(
              "Unsupported payment provider. KAKAO provider=" + provider);
      case NAVER ->
          throw new UnsupportedOperationException(
              "Unsupported payment provider. NAVER provider=" + provider);
      default ->
          throw new UnsupportedOperationException(
              "Unsupported payment provider. provider=" + provider);
    }
    return confirmResult;
  }
}

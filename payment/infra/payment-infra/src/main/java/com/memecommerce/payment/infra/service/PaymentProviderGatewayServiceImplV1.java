package com.memecommerce.payment.infra.service;

import com.memecommerce.payment.domain.entity.PaymentProvider;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.service.PaymentProviderServiceV1;
import com.memecommerce.payment.port.usecase.command.provider.ConfirmApplyProviderCommand;
import com.memecommerce.payment.port.usecase.command.provider.RefundOrderProviderCommand;
import com.memecommerce.payment.port.usecase.command.provider.RefundPromotionProviderCommand;
import com.memecommerce.payment.port.usecase.command.provider.toss.CancelTossPaymentCommand;
import com.memecommerce.payment.port.usecase.command.provider.toss.ConfirmTossPaymentCommand;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.payment.port.usecase.result.provider.RefundProviderResult;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentProviderGatewayServiceImplV1 implements PaymentProviderGatewayServiceV1 {

  private final PaymentProviderServiceV1 paymentProviderService;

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

  @Override
  public RefundProviderResult refundPromotion(RefundPromotionProviderCommand command) {
    PaymentProvider provider = PaymentProvider.from(command.getProvider());
    return callPG(provider, command);
  }

  private RefundProviderResult callPG(
      PaymentProvider provider, RefundPromotionProviderCommand command) {
    RefundProviderResult refundProviderResult;
    switch (provider) {
      case TOSS -> {
        CancelTossPaymentCommand tossCommand =
            CancelTossPaymentCommand.from(command);
        refundProviderResult = paymentProviderService.cancel(tossCommand);
      }
      case KAKAO -> throw new UnsupportedOperationException(
          "Unsupported payment provider. KAKAO provider=" + provider);
      case NAVER -> throw new UnsupportedOperationException(
          "Unsupported payment provider. NAVER provider=" + provider);
      default -> throw new UnsupportedOperationException(
          "Unsupported payment provider. provider=" + provider);
    }
    return refundProviderResult;
  }

  private RefundProviderResult callPG(
      PaymentProvider provider, RefundOrderProviderCommand command) {
    RefundProviderResult refundProviderResult;
    switch (provider) {
      case TOSS -> {
        // 1) Toss 환불 command로 변환
        CancelTossPaymentCommand tossCommand =
            CancelTossPaymentCommand.from(command);

        // 2) Toss 환불 요청
        refundProviderResult = paymentProviderService.cancel(tossCommand);
      }
      case KAKAO -> throw new UnsupportedOperationException(
          "Unsupported payment provider. KAKAO provider=" + provider);
      case NAVER -> throw new UnsupportedOperationException(
          "Unsupported payment provider. NAVER provider=" + provider);
      default -> throw new UnsupportedOperationException(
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
        ConfirmTossPaymentCommand tossCommand =
            ConfirmTossPaymentCommand.from(command);

        // 2) Toss 승인 요청
        confirmResult = paymentProviderService.confirm(tossCommand);
      }
      case KAKAO -> throw new UnsupportedOperationException(
          "Unsupported payment provider. KAKAO provider=" + provider);
      case NAVER -> throw new UnsupportedOperationException(
          "Unsupported payment provider. NAVER provider=" + provider);
      default -> throw new UnsupportedOperationException(
          "Unsupported payment provider. provider=" + provider);
    }
    return confirmResult;
  }
}

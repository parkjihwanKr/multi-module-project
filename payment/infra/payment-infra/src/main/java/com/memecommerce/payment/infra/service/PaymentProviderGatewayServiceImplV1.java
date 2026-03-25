package com.memecommerce.payment.infra.service;

import com.memecommerce.payment.domain.entity.PaymentProvider;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.service.PaymentProviderServiceV1;
import com.memecommerce.payment.port.usecase.command.provider.toss.CancelTossPaymentCommand;
import com.memecommerce.payment.port.usecase.command.provider.ConfirmApplyProviderCommand;
import com.memecommerce.payment.port.usecase.command.provider.RefundProviderCommand;
import com.memecommerce.payment.port.usecase.command.provider.toss.ConfirmTossPaymentCommand;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.payment.port.usecase.result.provider.RefundProviderResult;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentProviderGatewayServiceImplV1 implements PaymentProviderGatewayServiceV1 {

  private final PaymentProviderServiceV1 paymentProviderService;

  /**
   * PG confirm 결과(성공/실패 모두)에 대한 "시도"를 Payment 엔티티로 남긴다.
   * - PaymentFactory.from(spec, result)가 result 내용을 보고
   *   status / errorCode / errorMessage 등을 적절히 세팅하는 책임을 가진다고 가정.
   */
  @Override
  public ConfirmProviderResult confirmAndApply(ConfirmApplyProviderCommand command) {
    // 1) provider 문자열을 enum 으로 정규화
    PaymentProvider provider = PaymentProvider.from(command.getProvider());

    // 2) provider 별 PG confirm 호출 및 반환
    return callPG(provider, command);
  }

  @Override
  public RefundProviderResult refund(RefundProviderCommand command) {
    // 1) provider 문자열을 enum 으로 정규화
    PaymentProvider provider = PaymentProvider.from(command.getProvider());

    // 2) provider 별 PG confirm 호출 및 반환
    return callPG(provider, command);
  }

  private RefundProviderResult callPG(
      PaymentProvider provider, RefundProviderCommand command){
    RefundProviderResult refundProviderResult;
    switch (provider) {
      case TOSS -> {
        CancelTossPaymentCommand tossCommand =
            CancelTossPaymentCommand.from(command);
        refundProviderResult = paymentProviderService.cancel(tossCommand);
      }
      case KAKAO -> throw new UnsupportedOperationException(
          "지원하지 않는 결제 수단입니다. KAKAO provider=" + provider);
      case NAVER -> throw new UnsupportedOperationException(
          "지원하지 않는 결제 수단입니다. NAVER provider=" + provider);
      default -> throw new UnsupportedOperationException(
          "지원하지 않는 결제 수단입니다. provider=" + provider);
    }
    return refundProviderResult;
  }

  private ConfirmProviderResult callPG(
      PaymentProvider provider, ConfirmApplyProviderCommand command){
    ConfirmProviderResult confirmResult;
    switch (provider) {
      case TOSS -> {
        ConfirmTossPaymentCommand tossCommand =
            ConfirmTossPaymentCommand.from(command);
        confirmResult = paymentProviderService.confirm(tossCommand);
      }
      case KAKAO -> throw new UnsupportedOperationException(
          "지원하지 않는 결제 수단입니다. KAKAO provider=" + provider);
      case NAVER -> throw new UnsupportedOperationException(
          "지원하지 않는 결제 수단입니다. NAVER provider=" + provider);
      default -> throw new UnsupportedOperationException(
          "지원하지 않는 결제 수단입니다. provider=" + provider);
    }
    return confirmResult;
  }
}

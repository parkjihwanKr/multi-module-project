package com.memecommerce.payment.infra.service;

import com.memecommerce.payment.domain.converter.PaymentConfirmSpec;
import com.memecommerce.payment.domain.converter.TossPaymentConfirmSpec;
import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentProvider;
import com.memecommerce.payment.domain.factory.PaymentFactory;
import com.memecommerce.payment.domain.port.ProviderConfirmResult;
import com.memecommerce.payment.port.repository.PaymentRepositoryV1;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.payment.port.service.PaymentProviderServiceV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentCommandServiceImplV1 implements PaymentCommandServiceV1 {

  private final PaymentFactory paymentFactory;
  private final PaymentRepositoryV1 paymentRepository;
  private final PaymentProviderServiceV1 paymentProviderService;

  /**
   * PG confirm 결과(성공/실패 모두)에 대한 "시도"를 Payment 엔티티로 남긴다.
   * - PaymentFactory.from(spec, result)가 result 내용을 보고
   *   status / errorCode / errorMessage 등을 적절히 세팅하는 책임을 가진다고 가정.
   */
  @Override
  public Payment confirmAndApply(PaymentConfirmSpec spec) {

    // 1) provider 문자열을 enum 으로 정규화
    PaymentProvider provider = PaymentProvider.from(spec.getProvider());

    // 2) provider 별 PG confirm 호출
    ProviderConfirmResult confirmResult;
    switch (provider) {
      case TOSS -> {
        TossPaymentConfirmSpec tossSpec =
            TossPaymentConfirmSpec.convertToTossConfirmSpec(spec);
        confirmResult = paymentProviderService.confirm(
            tossSpec,
            spec.getOrderId(),
            spec.getTotalPrice()
        );
      }
      case KAKAO ->
          throw new UnsupportedOperationException(
              "지원하지 않는 결제 수단입니다. KAKAO provider=" + provider);
      case NAVER ->
          throw new UnsupportedOperationException(
              "지원하지 않는 결제 수단입니다. NAVER provider=" + provider);
      default -> throw new UnsupportedOperationException(
          "지원하지 않는 결제 수단입니다. provider=" + provider);
    }

    // 3) 성공/실패 여부와 관계없이 Payment 엔티티로 남김
    //    - 성공: status = CONFIRMED (예시)
    //    - 실패: status = FAILED, errorCode/errorMessage 채우는 로직은 PaymentFactory 안으로 위임
    Payment payment = paymentFactory.from(spec, confirmResult);
    paymentRepository.save(payment);

    return payment;
  }
}

package com.memecommerce.promotion.app.policy;

import com.memecommerce.payment.port.snapshot.PaymentSnapshot;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import java.math.BigDecimal;

public class PromotionPaymentPolicyImplV1 implements PromotionPaymentPolicy {
  private static final String PAYMENT_STATUS_SUCCEEDED = "SUCCEEDED";
  private static final String PROVIDER_STATUS_DONE = "DONE";

  @Override
  public void validate(Promotion promotion, PaymentSnapshot paymentSnapshot) {
    if (promotion == null || paymentSnapshot == null) {
      throw new PromotionCustomException(PromotionExceptionCode.INVALID_REGISTRATION_REQUEST);
    }

    if (promotion.getStatus() != PromotionStatus.PAYMENT_PENDING) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "결제 대기 상태의 프로모션만 심사 요청으로 전환할 수 있습니다.");
    }

    if (!promotion.getId().equals(paymentSnapshot.getId())) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "프로모션 ID와 결제 ID가 일치하지 않습니다.");
    }

    if (!PAYMENT_STATUS_SUCCEEDED.equals(paymentSnapshot.getStatus())
        || !PROVIDER_STATUS_DONE.equals(paymentSnapshot.getProviderStatus())) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "프로모션 요금 결제가 완료되지 않았습니다.");
    }

    if (paymentSnapshot.getAmount() == null
        || BigDecimal.valueOf(paymentSnapshot.getAmount()).compareTo(promotion.getPromotionFee()) != 0) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "프로모션 요금과 결제 금액이 일치하지 않습니다.");
    }
  }
}

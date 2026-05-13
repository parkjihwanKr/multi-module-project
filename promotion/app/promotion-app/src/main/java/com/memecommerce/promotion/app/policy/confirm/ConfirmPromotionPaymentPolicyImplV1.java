package com.memecommerce.promotion.app.policy.confirm;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.port.usecase.request.ConfirmPromotionPaymentRequest;
import java.math.BigDecimal;

public class ConfirmPromotionPaymentPolicyImplV1 implements ConfirmPromotionPaymentPolicy {
  @Override
  public void validate(Promotion before, ConfirmPromotionPaymentRequest request) {
    if (!request.getSub().equals(before.getUserSub())) {
      throw new PromotionCustomException(PromotionExceptionCode.PRODUCT_OWNER_MISMATCH);
    }
    if (before.getStatus() != PromotionStatus.PAYMENT_PENDING) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "Only PAYMENT_PENDING promotions can be paid.");
    }
    if (before.getPromotionFee() == null
        || BigDecimal.valueOf(request.getAmount()).compareTo(before.getPromotionFee()) != 0) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "Promotion fee and payment amount do not match.");
    }
  }
}

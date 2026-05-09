package com.memecommerce.promotion.app.policy;

import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import java.time.Instant;

public class PromotionRegistrationPolicyImplV1 implements PromotionRegistrationPolicy {

  @Override
  public void validate(
      String requesterSub,
      String promotionProductId,
      String productSnapshotId,
      String productOwnerSub,
      Instant productOnSalesStartAt,
      Instant productOnSalesEndAt,
      Instant startAt,
      Instant endAt) {
    if (requesterSub == null
        || requesterSub.isBlank()
        || promotionProductId == null
        || promotionProductId.isBlank()
        || productSnapshotId == null
        || productSnapshotId.isBlank()
        || productOwnerSub == null
        || productOwnerSub.isBlank()
        || productOnSalesStartAt == null
        || productOnSalesEndAt == null
        || startAt == null
        || endAt == null) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST);
    }

    if (!promotionProductId.equals(productSnapshotId)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "프로모션 요청 상품 ID와 조회된 상품 ID가 일치하지 않습니다.");
    }

    if (!requesterSub.equals(productOwnerSub)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.PRODUCT_OWNER_MISMATCH);
    }

    if (!productOnSalesStartAt.isBefore(productOnSalesEndAt)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "상품 판매 시작 일시는 상품 판매 종료 일시보다 이전이어야 합니다.");
    }

    if (!startAt.isBefore(endAt)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "프로모션 시작 일시는 종료 일시보다 이전이어야 합니다.");
    }

    if (startAt.isBefore(productOnSalesStartAt) || endAt.isAfter(productOnSalesEndAt)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "프로모션 기간은 상품 판매 기간 안에 존재해야 합니다.");
    }
  }
}

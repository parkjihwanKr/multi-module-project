package com.memecommerce.promotion.app.policy.register;

import com.memecommerce.promotion.app.policy.PromotionPeriodWindowValidator;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import java.time.Instant;

public class RegisterPromotionPolicyImplV1 implements RegisterPromotionPolicy {

  @Override
  public void validate(
      String requesterSub, String promotionProductId, String productSnapshotId,
      String productOwnerSub, Instant productOnSalesStartAt, Instant productOnSalesEndAt,
      Instant startAt, Instant endAt) {

    // 1) 프로모션 등록 요청 필수값 검증
    if (requesterSub == null || requesterSub.isBlank()
        || promotionProductId == null || promotionProductId.isBlank()
        || productSnapshotId == null || productSnapshotId.isBlank()
        || productOwnerSub == null || productOwnerSub.isBlank()
        || startAt == null
        || endAt == null) {
      throw new PromotionCustomException(PromotionExceptionCode.INVALID_REGISTRATION_REQUEST);
    }

    // 2) 요청 상품과 조회된 상품 스냅샷의 동일성 검증
    if (!promotionProductId.equals(productSnapshotId)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "프로모션 요청 상품 ID와 조회된 상품 ID가 일치하지 않습니다.");
    }

    // 3) 프로모션 요청자와 상품 소유자의 일치 여부 검증
    if (!requesterSub.equals(productOwnerSub))
      throw new PromotionCustomException(PromotionExceptionCode.PRODUCT_OWNER_MISMATCH);

    // 4) 상품 판매 기간의 시작/종료 순서 검증
    if ((productOnSalesStartAt == null) != (productOnSalesEndAt == null)) {
      throw new PromotionCustomException(PromotionExceptionCode.INVALID_REGISTRATION_REQUEST);
    }

    if (productOnSalesStartAt != null && !productOnSalesStartAt.isBefore(productOnSalesEndAt)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "상품 판매 시작 일시는 상품 판매 종료 일시보다 이전이어야 합니다.");
    }

    // 5) 프로모션 기간의 시작/종료 순서 검증
    if (!startAt.isBefore(endAt)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "프로모션 시작 일시는 종료 일시보다 이전이어야 합니다.");
    }

    // 6) 프로모션 기간 요일/시간 검증
    PromotionPeriodWindowValidator.validate(startAt, endAt);

    // 7) 프로모션 기간이 상품 판매 기간 안에 포함되는지 검증
    if (productOnSalesStartAt != null
        && (startAt.isBefore(productOnSalesStartAt) || endAt.isAfter(productOnSalesEndAt))) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "프로모션 기간은 상품 판매 기간 안에 존재해야 합니다.");
    }
  }
}

package com.memecommerce.promotion.app.policy.patch;

import com.memecommerce.product.port.snapshot.ProductSalesSnapshot;
import com.memecommerce.promotion.app.policy.PromotionPeriodWindowValidator;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.port.usecase.request.PatchPromotionRequest;
import java.time.Instant;

public class PatchPromotionPolicyImplV1 implements PatchPromotionPolicy {

  @Override
  public void validate(
      Promotion before,
      PatchPromotionRequest request,
      ProductSalesSnapshot productSalesSnapshot) {
    if (before == null || request == null || productSalesSnapshot == null) {
      throw new PromotionCustomException(PromotionExceptionCode.INVALID_REGISTRATION_REQUEST);
    }

    if (!request.getSub().equals(before.getUserSub())) {
      throw new PromotionCustomException(PromotionExceptionCode.PRODUCT_OWNER_MISMATCH);
    }

    if (!PromotionStatus.isAllowedPatchStatus(before.getStatus())) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "등록 또는 거절 상태의 프로모션만 수정할 수 있습니다.");
    }

    if (request.getStatus() != null && request.getStatus() != before.getStatus()) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "프로모션 상태 변경은 승인/거절 전용 프로세스로 처리해야 합니다.");
    }

    if (!before.getProductId().equals(productSalesSnapshot.getId())) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "프로모션 상품 ID와 조회된 상품 ID가 일치하지 않습니다.");
    }

    Instant nextStartAt = request.getStartAt() == null ? before.getStartAt() : request.getStartAt();
    Instant nextEndAt = request.getEndAt() == null ? before.getEndAt() : request.getEndAt();

    boolean periodPatchRequested = request.getStartAt() != null || request.getEndAt() != null;
    if (periodPatchRequested
        && before.getStartAt().equals(nextStartAt)
        && before.getEndAt().equals(nextEndAt)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "요청한 시작 일시/종료 일시가 기존 시작 일시/종료 일시와 같습니다.");
    }

    if (nextStartAt == null || nextEndAt == null || !nextStartAt.isBefore(nextEndAt)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "프로모션 시작 일시는 종료 일시보다 이전이어야 합니다.");
    }

    // 1) 프로모션 기간 요일/시간 검증
    PromotionPeriodWindowValidator.validate(nextStartAt, nextEndAt);

    if (productSalesSnapshot.getSaleStartAt() == null
        || productSalesSnapshot.getSaleEndAt() == null
        || !productSalesSnapshot.getSaleStartAt().isBefore(productSalesSnapshot.getSaleEndAt())) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "상품 판매 기간이 올바르지 않습니다.");
    }

    if (nextStartAt.isBefore(productSalesSnapshot.getSaleStartAt())
        || nextEndAt.isAfter(productSalesSnapshot.getSaleEndAt())) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "프로모션 기간은 상품 판매 기간 안에 존재해야 합니다.");
    }
  }
}

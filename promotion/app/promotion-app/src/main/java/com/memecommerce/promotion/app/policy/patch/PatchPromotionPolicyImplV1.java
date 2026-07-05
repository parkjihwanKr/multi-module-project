package com.memecommerce.promotion.app.policy.patch;

import com.memecommerce.promotion.contract.usecase.request.PatchPromotionRequest;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.domain.validator.PromotionPeriodWindowValidator;
import com.memecommerce.promotion.port.snapshot.PromotionTargetSnapshot;
import java.time.Instant;

public class PatchPromotionPolicyImplV1 implements PatchPromotionPolicy {

  @Override
  public void validate(
      Promotion before,
      PatchPromotionRequest request,
      PromotionTargetSnapshot targetSnapshot) {
    if (before == null || request == null || targetSnapshot == null) {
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
    if (request.getStatus() != null && request.getStatus() != before.getStatus().getCode()) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "프로모션 상태 변경은 전용 프로세스로 처리해야 합니다.");
    }
    if (before.getTargetType() != targetSnapshot.getType()
        || !before.getTargetId().equals(targetSnapshot.getId())) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "프로모션 대상이 일치하지 않습니다.");
    }

    Instant nextStartAt = request.getStartAt() == null ? before.getStartAt() : request.getStartAt();
    Instant nextEndAt = request.getEndAt() == null ? before.getEndAt() : request.getEndAt();
    boolean periodPatchRequested = request.getStartAt() != null || request.getEndAt() != null;
    if (periodPatchRequested
        && before.getStartAt().equals(nextStartAt)
        && before.getEndAt().equals(nextEndAt)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "요청한 프로모션 기간이 기존 기간과 같습니다.");
    }
    if (nextStartAt == null || nextEndAt == null || !nextStartAt.isBefore(nextEndAt)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "프로모션 시작 일시는 종료 일시보다 이전이어야 합니다.");
    }

    PromotionPeriodWindowValidator.validate(nextStartAt, nextEndAt);
    if ((targetSnapshot.getSaleStartAt() == null) != (targetSnapshot.getSaleEndAt() == null)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "프로모션 대상의 판매 기간이 올바르지 않습니다.");
    }
    if (targetSnapshot.getSaleStartAt() != null
        && (nextStartAt.isBefore(targetSnapshot.getSaleStartAt())
            || nextEndAt.isAfter(targetSnapshot.getSaleEndAt()))) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "프로모션 기간은 대상 판매 기간 안에 있어야 합니다.");
    }
  }
}

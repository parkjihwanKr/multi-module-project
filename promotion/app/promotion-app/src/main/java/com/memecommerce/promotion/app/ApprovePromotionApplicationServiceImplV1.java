package com.memecommerce.promotion.app;

import com.memecommerce.promotion.app.policy.PromotionPolicies;
import com.memecommerce.promotion.contract.app.ApprovePromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.request.ApprovePromotionFinalRequest;
import com.memecommerce.promotion.contract.usecase.request.ApprovePromotionRequest;
import com.memecommerce.promotion.contract.usecase.request.ApproveRequesterPromotionFinalRequest;
import com.memecommerce.promotion.contract.usecase.response.ApprovePromotionFinalResponse;
import com.memecommerce.promotion.contract.usecase.response.ApproveRequesterPromotionFinalResponse;
import com.memecommerce.promotion.contract.usecase.response.PatchPromotionResponse;
import com.memecommerce.promotion.contract.usecase.support.PromotionResponseSupport;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionCancelReason;
import com.memecommerce.promotion.domain.entity.PromotionRejectReason;
import com.memecommerce.promotion.port.query.service.PromotionQueryServiceV1;
import com.memecommerce.promotion.port.service.PromotionCommandServiceV1;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ApprovePromotionApplicationServiceImplV1 implements ApprovePromotionApplicationServiceV1 {
  private final PromotionQueryServiceV1 queryService;
  private final PromotionCommandServiceV1 commandService;
  private final PromotionPolicies policies;

  @Override
  public PatchPromotionResponse approve(ApprovePromotionRequest request) {
    // 1) 승인 또는 거절 대상 Promotion 조회
    Promotion before = queryService.getById(request.getId());

    // 2) flags에 맞는 상태 전이 정책 검증 및 저장 요청 생성
    Promotion after;
    if (request.isFlags()) {
      policies.validateApply(before.getStatus(), null);
      after = commandService.patch(PatchPromotionCommand.approve(request.getId(), before));
    } else {
      policies.validateReject(before.getStatus(), PromotionCancelReason.from(request.getCancelReason()));
      after = commandService.patch(PatchPromotionCommand.reject(
          request.getId(), request.getCancelReason(), before.getUserSub(), before.getStatus()));
    }

    // 3) 처리 결과 응답 변환
    return toResponse(after);
  }

  @Override
  public ApprovePromotionFinalResponse approveFinal(ApprovePromotionFinalRequest request) {
    Promotion before = queryService.getById(request.getId());

    policies.validateApproveFinal(request.getSub(), request.getRole(), before.getStatus());
    validateFinalRejectReason(request);

    Promotion after = commandService.patch(
        PatchPromotionCommand.approveFinal(
            request.getId(),
            before,
            request.isFlags(),
            request.getRejectReason(),
            request.getRejectReasonDetail()));

    return toApproveFinalResponse(after);
  }

  @Override
  public ApproveRequesterPromotionFinalResponse approveRequesterFinal(
      ApproveRequesterPromotionFinalRequest request) {
    Promotion before = queryService.getById(request.getId());
    validateRequesterFinal(request, before);

    Promotion after = commandService.patch(PatchPromotionCommand.approveRequesterFinal(
        request.getId(),
        before,
        request.isFlags(),
        request.getRejectReason(),
        request.getRejectReasonDetail()));
    return toApproveRequesterFinalResponse(after);
  }

  private PatchPromotionResponse toResponse(Promotion promotion) {
    return PatchPromotionResponse.of(
        promotion.getId(),
        promotion.getTargetType().getCode(),
        promotion.getTargetId(),
        promotion.getUserSub(),
        promotion.getType().getCode(),
        promotion.getStatus().getCode(),
        promotion.getPreviousStatus() == null ? null : promotion.getPreviousStatus().getCode(),
        promotion.getCancelReason() == null ? null : promotion.getCancelReason().getCode(),
        promotion.getTitle(),
        promotion.getDescription(),
        PromotionResponseSupport.decimal(promotion.getPromotionFee()),
        PromotionResponseSupport.isoInstant(promotion.getStartAt()),
        PromotionResponseSupport.isoInstant(promotion.getEndAt()),
        PromotionResponseSupport.isoInstant(promotion.getCreatedAt()),
        PromotionResponseSupport.isoInstant(promotion.getUpdatedAt()),
        PromotionResponseSupport.isoInstant(promotion.getDeletedAt()));
  }
  private ApproveRequesterPromotionFinalResponse toApproveRequesterFinalResponse(Promotion promotion) {
    return ApproveRequesterPromotionFinalResponse.of(
        promotion.getId(), promotion.getTargetType().getCode(), promotion.getTargetId(),
        promotion.getUserSub(), promotion.getType().getCode(), promotion.getStatus().getCode(),
        promotion.getPreviousStatus() == null ? null : promotion.getPreviousStatus().getCode(),
        promotion.getCancelReason() == null ? null : promotion.getCancelReason().getCode(),
        promotion.getTitle(), promotion.getDescription(),
        PromotionResponseSupport.decimal(promotion.getPromotionFee()),
        PromotionResponseSupport.isoInstant(promotion.getStartAt()),
        PromotionResponseSupport.isoInstant(promotion.getEndAt()),
        PromotionResponseSupport.isoInstant(promotion.getCreatedAt()),
        PromotionResponseSupport.isoInstant(promotion.getUpdatedAt()),
        PromotionResponseSupport.isoInstant(promotion.getDeletedAt()));
  }

  private ApprovePromotionFinalResponse toApproveFinalResponse(Promotion promotion) {
    return ApprovePromotionFinalResponse.of(
        promotion.getId(),
        promotion.getTargetType().getCode(),
        promotion.getTargetId(),
        promotion.getUserSub(),
        promotion.getType().getCode(),
        promotion.getStatus().getCode(),
        promotion.getPreviousStatus() == null ? null : promotion.getPreviousStatus().getCode(),
        promotion.getCancelReason() == null ? null : promotion.getCancelReason().getCode(),
        promotion.getRejectReason() == null ? null : promotion.getRejectReason().getCode(),
        promotion.getRejectReasonDetail(),
        promotion.getTitle(),
        promotion.getDescription(),
        PromotionResponseSupport.decimal(promotion.getPromotionFee()),
        PromotionResponseSupport.isoInstant(promotion.getStartAt()),
        PromotionResponseSupport.isoInstant(promotion.getEndAt()),
        PromotionResponseSupport.isoInstant(promotion.getCreatedAt()),
        PromotionResponseSupport.isoInstant(promotion.getUpdatedAt()),
        PromotionResponseSupport.isoInstant(promotion.getDeletedAt()));
  }

  private static void validateFinalRejectReason(ApprovePromotionFinalRequest request) {
    if (!request.isFlags()
        && PromotionRejectReason.fromCode(request.getRejectReason())
            != PromotionRejectReason.ADMIN_IMAGE_POLICY_VIOLATION) {
      throw new IllegalArgumentException("관리자 최종 거절은 이미지 정책 위반 사유만 사용할 수 있습니다.");
    }
  }

  private static void validateRequesterFinal(
      ApproveRequesterPromotionFinalRequest request, Promotion promotion) {
    if (!request.getSub().equals(promotion.getUserSub())) {
      throw new IllegalArgumentException("프로모션 최종안을 승인할 권한이 없습니다.");
    }
    if (promotion.getStatus()
        != com.memecommerce.promotion.domain.entity.PromotionStatus.FINALS_REQUESTER_PENDING) {
      throw new IllegalArgumentException("최종안 제출 상태의 프로모션만 처리할 수 있습니다.");
    }
    if (!request.isFlags()
        && PromotionRejectReason.fromCode(request.getRejectReason())
            != PromotionRejectReason.REQUESTER_IMAGE_NOT_APPROVED) {
      throw new IllegalArgumentException("요청자 최종 거절은 이미지 미승인 사유만 사용할 수 있습니다.");
    }
  }
}

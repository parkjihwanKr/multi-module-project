package com.memecommerce.promotion.app;

import com.memecommerce.promotion.contract.app.PatchPromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.request.PatchPromotionRequest;
import com.memecommerce.promotion.contract.usecase.response.PatchPromotionResponse;
import com.memecommerce.promotion.contract.usecase.support.PromotionResponseSupport;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.port.query.service.PromotionQueryServiceV1;
import com.memecommerce.promotion.port.service.PromotionCommandServiceV1;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PatchPromotionApplicationServiceImplV1 implements PatchPromotionApplicationServiceV1 {
  private final PromotionQueryServiceV1 queryService;
  private final PromotionCommandServiceV1 commandService;

  @Override
  public PatchPromotionResponse patch(PatchPromotionRequest request) {
    // 1) 프로모션 조회
    Promotion before = queryService.getById(request.getId());

    // 2) 프로모션 PAYMENT_PENDING 상태가 아니면, 수정 불가 - DRAFT_SUBMITED부터 불가능
    if (!before.getStatus().equals(PromotionStatus.PAYMENT_PENDING))
      throw new PromotionCustomException(PromotionExceptionCode.CAN_NOT_UPDATE);

    // 3) 프로모션 상태 검증
    PromotionStatus nextStatus = patchStatus(request);
    PromotionStatus previousStatus =
        nextStatus != null && nextStatus != before.getStatus()
            ? before.getStatus()
            : null;

    // 4) 프로모션 수정 요청
    Promotion after =
        commandService.patch(
            PatchPromotionCommand.of(
                before.getUserSub(),
                before.getId(),
                nextStatus,
                null,
                previousStatus,
                request.getTitle(),
                request.getDescription(),
                request.getPromotionFee(),
                request.getStartAt(),
                request.getEndAt(),
                request.getCancelReason(),
                null));

    // 5) 프로모션 수정 응답
    return toResponse(after);
  }

  private PatchPromotionResponse toResponse(Promotion promotion) {
    return PatchPromotionResponse.of(
        promotion.getId(),
        promotion.getTargetType().getCode(),
        promotion.getTargetId(),
        promotion.getUserSub(),
        promotion.getType().getCode(),
        promotion.getStatus().getCode(),
        statusCode(promotion.getPreviousStatus()),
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

  private PromotionStatus patchStatus(PatchPromotionRequest request) {
    return request.getStatus() == null
        ? null
        : PromotionStatus.fromCode(request.getStatus());
  }

  private String statusCode(PromotionStatus status) {
    return status == null ? null : status.getCode();
  }
}

package com.memecommerce.promotion.infra.export.service;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionCancelReason;
import com.memecommerce.promotion.domain.entity.PromotionImageRef;
import com.memecommerce.promotion.domain.entity.PromotionImageRefStatus;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.entity.PromotionTargetType;
import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.domain.factory.PromotionFactory;
import com.memecommerce.promotion.infra.export.repository.PromotionOutboundDdbAdapterV1;
import com.memecommerce.promotion.infra.register.repository.RegisterPromotionTxnDdbAdapterV1;
import com.memecommerce.promotion.infra.repository.PromotionTxnDdbAdapterV1;
import com.memecommerce.promotion.port.export.service.PromotionCommandOutboundPortV1;
import com.memecommerce.promotion.port.export.usecase.command.CancelPromotionForRefundCommand;
import com.memecommerce.promotion.port.export.usecase.command.PatchPromotionOwnerNicknameCommand;
import com.memecommerce.promotion.port.export.usecase.command.RegisterPromotionCommand;
import com.memecommerce.promotion.port.export.usecase.command.RegisterPromotionImageCommand;
import com.memecommerce.promotion.port.export.usecase.command.SubmitPromotionFinalImageCommand;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PromotionCommandOutboundPortImplV1 implements PromotionCommandOutboundPortV1 {

  private final PromotionOutboundDdbAdapterV1 adapter;
  private final Clock clock;
  private final PromotionFactory factory;
  private final RegisterPromotionTxnDdbAdapterV1 registerAdapter;
  private final PromotionTxnDdbAdapterV1 txnAdapter;

  @Override
  public void patchOwnerNickname(PatchPromotionOwnerNicknameCommand command) {
    adapter.patchOwnerNickname(command, Instant.now(clock));
  }

  @Override
  public void register(RegisterPromotionCommand command) {
    // 1) 이미지와 등록 요청으로 프로모션을 생성한다.
    Instant now = Instant.now(clock);
    Promotion promotion =
        factory.register(
            command.getId(),
            PromotionTargetType.from(command.getTargetType()),
            command.getTargetId(),
            command.getTargetName(),
            command.getTargetStatus(),
            command.getTargetSaleStartAt(),
            command.getTargetSaleEndAt(),
            command.getSub(),
            PromotionType.from(command.getType()),
            command.getTitle(),
            command.getDescription(),
            command.getPromotionFee(),
            command.getStartAt(),
            command.getEndAt(),
            PromotionImageRef.of(
                command.getImage().fileId(),
                command.getImage().bucket(),
                command.getImage().key(),
                command.getImage().contentType(),
                command.getImage().size(),
                true,
                PromotionImageRefStatus.PENDING,
                null,
                command.getImage().createdAt(),
                command.getImage().createdAt()),
            now);

    // 2) 프로모션과 요약 정보를 트랜잭션으로 저장한다.
    registerAdapter.create(promotion);
  }

  @Override
  public void registerImage(RegisterPromotionImageCommand command) {
    adapter.submitFinalImage(
        SubmitPromotionFinalImageCommand.forFinalsPending(command.promotionId(), command.image()),
        Instant.now(clock));
  }

  @Override
  public void submitFinalImage(SubmitPromotionFinalImageCommand command) {
    adapter.submitFinalImage(command, Instant.now(clock));
  }

  @Override
  public void cancelForRefund(CancelPromotionForRefundCommand command) {
    // 1) 현재 상태를 조회하여 중복 취소를 건너뛴다.
    Instant now = Instant.now(clock);

    Promotion promotion =
        adapter
            .getById(command.promotionId())
            .orElseThrow(() -> new PromotionCustomException(PromotionExceptionCode.NOT_FOUND));
    if (promotion.getStatus() == PromotionStatus.CANCELLED) {
      return;
    }

    // 2) 조회한 상태를 조건으로 취소 상태와 요약을 함께 갱신한다.
    txnAdapter.patch(
        PatchPromotionCommand.refund(PromotionCancelReason.USER_REQUESTED.getCode(), promotion),
        now);
  }
}

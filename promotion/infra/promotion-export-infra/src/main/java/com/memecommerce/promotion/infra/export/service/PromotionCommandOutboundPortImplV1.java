package com.memecommerce.promotion.infra.export.service;

import com.memecommerce.promotion.infra.export.repository.PromotionOutboundDdbAdapterV1;
import com.memecommerce.promotion.port.export.service.PromotionCommandOutboundPortV1;
import com.memecommerce.promotion.port.export.usecase.command.PatchPromotionOwnerNicknameCommand;
import com.memecommerce.promotion.port.export.usecase.command.RegisterPromotionCommand;
import com.memecommerce.promotion.port.export.usecase.command.RegisterPromotionImageCommand;
import com.memecommerce.promotion.port.export.usecase.command.SubmitPromotionFinalImageCommand;
import com.memecommerce.promotion.port.export.usecase.command.CancelPromotionForRefundCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PromotionCommandOutboundPortImplV1 implements PromotionCommandOutboundPortV1 {

  private final PromotionOutboundDdbAdapterV1 adapter;
  private final Clock clock;

  @Override
  public void patchOwnerNickname(PatchPromotionOwnerNicknameCommand command) {
    adapter.patchOwnerNickname(command, Instant.now(clock));
  }

  @Override
  public void register(RegisterPromotionCommand command) {
    adapter.register(command, Instant.now(clock));
  }

  @Override
  public void registerImage(RegisterPromotionImageCommand command) {
    adapter.registerImage(command, Instant.now(clock));
  }

  @Override
  public void submitFinalImage(SubmitPromotionFinalImageCommand command) {
    adapter.submitFinalImage(command, Instant.now(clock));
  }

  @Override
  public void cancelForRefund(CancelPromotionForRefundCommand command) {
    adapter.cancelForRefund(command, Instant.now(clock));
  }
}

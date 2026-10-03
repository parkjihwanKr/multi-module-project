package com.memecommerce.promotion.port.export.service;

import com.memecommerce.promotion.port.export.usecase.command.PatchPromotionOwnerNicknameCommand;
import com.memecommerce.promotion.port.export.usecase.command.RegisterPromotionCommand;
import com.memecommerce.promotion.port.export.usecase.command.RegisterPromotionImageCommand;
import com.memecommerce.promotion.port.export.usecase.command.SubmitPromotionFinalImageCommand;
import com.memecommerce.promotion.port.export.usecase.command.CancelPromotionForRefundCommand;

public interface PromotionCommandOutboundPortV1 {
  void patchOwnerNickname(PatchPromotionOwnerNicknameCommand command);
  void register(RegisterPromotionCommand command);
  void registerImage(RegisterPromotionImageCommand command);
  void submitFinalImage(SubmitPromotionFinalImageCommand command);
  void cancelForRefund(CancelPromotionForRefundCommand command);
}
